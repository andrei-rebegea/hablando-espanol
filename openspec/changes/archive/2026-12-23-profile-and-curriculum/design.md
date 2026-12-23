# Design

## Context

The repository has one module, `conjugation` (see `openspec/specs/verb-conjugation/spec.md`): a plain-Java engine exposed as a Spring bean, with no persistence and no web layer. This change adds the first user-facing application around it. Requirements are in this change's five delta specs; motivation and scope are in `proposal.md`.

Constraints:
- Local-first: one machine, no external services. PostgreSQL is not installed; Podman is (no Docker, no sudo needed for rootless containers).
- No third-party copyrighted files in git (project rule): libraries come through Maven, never as committed files.
- UI texts in Romanian through localization files; code and docs in English.
- Accounts and login must be addable later without migrating learner data.

## Goals / Non-Goals

**Goals:**
- Module boundaries that later changes (tutor, notebook, voice, MCP) can plug into: learner data owned by one module per concern, connected through events and small public APIs.
- Content (DELE structure, curriculum) as reviewed data files, validated at startup.
- A UI that is simple to build and read: server-rendered pages, no frontend build.

**Non-Goals:**
- Visual design beyond a clean, readable layout.
- Persisting a drill that is in progress across server restarts.
- Spaced repetition scheduling (answers are stored so a later change can add it).

## Decisions

### Modules and dependencies

```
  web ---------> profile, curriculum, progress      (lessons page, chooser, layout)
  drills ------> curriculum, conjugation, profile   (publishes AnswerChecked, DrillFinished)
  progress ----> curriculum, dele, profile, drills  (listens to drills events and ProfileDeleted)
  curriculum --> conjugation, dele, profile (only the CefrLevel enum)
  profile, dele, conjugation: no dependencies on other modules

  No cycles: curriculum never asks progress; it is given the finished lessons.
```

- `profile`: profiles, validation, `CurrentProfile`. Publishes `ProfileDeleted`.
- `dele`: loads and validates `dele/dele-structure.yaml`; pass rule; task lookup.
- `curriculum`: loads `curriculum/a2-b1.yaml`, validates it against `conjugation` and `dele` (it uses `profile` only for the `CefrLevel` enum), and answers "starting point" and "next lesson" as pure functions of a level and a set of finished lesson ids passed in by the caller.
- `drills`: generates drills, checks answers with the engine, keeps the attempt in the HTTP session, publishes `AnswerChecked` and `DrillFinished`.
- `progress`: stores sessions and answers (listening to the events above and to `ProfileDeleted`), computes the statistics, and offers a query for a profile's finished lesson ids.
- `web`: shared layout, the request interceptor, the chooser and the lessons page, which combines `progress` (finished lessons) and `curriculum` (next lesson). Other pages live in the module that owns their data (`profile`: create and edit; `drills`: the drill; `progress`: statistics).

Events go through Spring Modulith's `@ApplicationModuleListener` with the JDBC event publication registry, so a listener failure does not lose the event. Listeners run after the publishing transaction commits, in their own transaction, and synchronously (`@TransactionalEventListener` with a new transaction, which is `@ApplicationModuleListener` without `@Async`, since Spring Modulith otherwise runs module listeners asynchronously), so the page shown after a finished drill already includes the recorded session. This is also the pattern later modules will use (the tutor and notebook will listen to `AnswerChecked`).

Alternative considered: `drills` calling `progress` directly. Rejected: it couples practice to statistics, and later consumers of answers (notebook, spaced repetition) would each need another direct call.

### Persistence: PostgreSQL + Spring Data JDBC + Flyway

- PostgreSQL with the pgvector image (`pgvector/pgvector`, a recent major version), so the later RAG change needs no database switch.
- Spring Data JDBC rather than JPA: aggregates are small (profile, session, answer), there is no lazy loading to reason about, and SQL stays visible. Each module has its own tables and Flyway migrations (`db/migration/V<n>__<module>_<what>.sql`).
- Every learner table has a `profile_id` column with a foreign key to `profile`. Deleting a profile deletes its rows in the same transaction through `ON DELETE CASCADE`; `ProfileDeleted` is still published for modules that keep non-relational data later.
- Times are stored as `timestamptz`; "today" and day windows are computed in the system default time zone through an injectable `java.time.Clock`, so tests control time.

Alternative considered: H2 or SQLite for simplicity. Rejected: pgvector is planned, and two databases (one for tests, one for real) hide differences.

### Running PostgreSQL with Podman

A `compose.yaml` at the project root defines the database. Spring Boot's Docker Compose support starts it with the application when the `docker compose` command is available; with Podman this needs `podman compose` or a `docker` alias, which a spike task checks first. Tests use Testcontainers against the Podman socket (`DOCKER_HOST=unix:///run/user/<uid>/podman/podman.sock`). If Podman integration does not work for either, the fallback is a documented `podman run` command and a plain `spring.datasource` configuration; the spike task decides and documents it in the README.

### Current profile: one interface, session implementation now

`CurrentProfile` (in `profile`'s API) returns the active profile or "none". The implementation reads a profile id from the HTTP session. A `HandlerInterceptor` in `web` sends requests for learner pages to the chooser when there is no current profile, and to profile creation when no profile exists.

Login later means a second implementation that maps the authenticated account to its profile. No table changes: an `account` table with a `profile_id` is added next to it.

### Content files

- `src/main/resources/dele/dele-structure.yaml`: levels → tests → tasks. Each test has an id (`P1`..`P4`), skills, a primary skill, minutes, preparation minutes, points, a group number; each task has an id, a type, a short description in our own words, an item count. Each level, test and task has `source` and `verified: true|false`.
- `src/main/resources/curriculum/a2-b1.yaml`: an ordered list of lessons with id (`a2-01` ...), level, Romanian title, grammar targets (tense names from the `Tense` enum + persons), verbs, skill, optional DELE task ids.
- Both are loaded once at startup into immutable objects and validated; any error fails startup with a message naming the entry. A test loads the real files, so a broken file also fails the build.
- The curriculum is written for this project following the order of the Instituto Cervantes Plan Curricular inventory (A2, B1), in our own words. Language decisions (which forms, which usage) follow current everyday Castilian usage.

### Skill and grading group of a lesson

A lesson's grading group for the target level is taken from its DELE task ids when it has them (the group of the task's test), otherwise from its skill through the test whose primary skill it is. This handles C1, where several tests mix skills. Conjugation drills practise language use, which DELE B2 assesses in reading task `B2.P1.T4`, so drill-only lessons are tagged `reading` with that task. Until voice and listening content exist, group 2 will therefore show no practice, which is the honest result.

### Drill generation and checking

- Items: verbs × tenses × persons from the lesson, filtered by the Castilian option, sampled without immediate repetition with a `java.util.random.RandomGenerator`. The seed is random per attempt in production and fixed in tests. At least one `vosotros` item when allowed.
- Cues: a small table in the curriculum resources maps each tense to a few Spanish time or context markers (`ayer`, `hoy`, `mañana`, `de pequeño`, `si pudiera`...), so that items read like the start of a sentence without needing an LLM.
- Checking: normalize case and spaces, then compare with every variant of the expected form. If no match, compare with accent marks removed (accent-only mistake). If still no match, search the verb's full paradigm for the answer (another tense or person, reported by name). For pronominal verbs, also compare the answer with the expected form without its pronoun, to report a missing pronoun.
- The attempt (items, answers so far) lives in the HTTP session; each answer is sent with htmx and the page shows feedback in place.

### Web layer

Thymeleaf templates with a shared layout, htmx for answering items and showing feedback without reloading the page. htmx comes from a WebJar dependency, not a committed file. Messages in `messages.properties` (Romanian, the default and only locale for now). Pages: chooser, create and edit profile, lessons list, lesson, drill, profile statistics.

### Progress computation

- Lessons per day: sessions finished today, and sessions in the last 14 days divided by 14.
- Consistency: distinct days with at least one session in the last 28 days.
- Needed lessons: the estimated hours of each level step from the current level to the target (`hablando.progress.level-hours.*` in `application.yaml`), times 2, minus the finished sessions of lessons at or above the current level (lessons below it are review, so raising the current level does not count earlier lessons twice). Defaults: 100 h (A1→A2), 200 h (A2→B1), 200 h (B1→B2), 200 h (B2→C1), from commonly cited guided-learning-hour figures. Shown to the learner as estimates.
- Needed pace: needed lessons divided by the days left until the target date; on track when the recent pace is at least the needed pace.

## Risks / Trade-offs

- [Podman does not work with Spring Boot Docker Compose support or Testcontainers] → Spike task first; documented fallback with `podman run` and plain datasource settings.
- [Curriculum quality: written by an LLM, the learner cannot review Spanish at A2] → Follow the Plan Curricular order; tenses and forms come from the validated engine; the curriculum file is checked against the engine at startup; lessons can be reordered later without code changes.
- [Hour estimates are rough and may discourage or mislead] → Configurable, labelled as estimates in the UI, and the needed and recent paces are shown, not only the verdict.
- [DELE data partly unverified] → Every entry carries `verified`; the list of unverified entries is easy to produce and review when the official site is back.
- [Drill state lost on restart] → Accepted: an attempt is at most one lesson; finished lessons and answers are already stored.
- [Group 2 always shows no practice until listening and speaking content exist] → Accepted and explained in the warning text.

## Migration Plan

First database in the project: Flyway creates the schema on the first start. No existing data. Rollback is dropping the database volume.
