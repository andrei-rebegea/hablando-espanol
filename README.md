# Hablando Español

A local application for learning Spanish from Spain (Castilian), built for native Romanian speakers.
It focuses on verbs in context, daily 30-minute lessons, spaced repetition of past lessons and
preparation for the DELE exams (B1–C1). All AI features run locally (Ollama), with no external APIs.

The project is also a portfolio piece: Spring Boot, Spring Modulith, Spring AI, RAG and an MCP server.

## Status

Under construction. What works today:

- **Learner profiles** without passwords: a "who is learning today?" screen, each profile with a self-assessed
  level (A1–B2), a target (B1, B2 or C1) with a date, and a "Castilian Spanish with *vosotros*" option.
- **A2 → B1 curriculum**: 46 lessons of 30 minutes, from the present tense to the present subjunctive.
- **Lesson explanations**: every lesson opens with the rules in Romanian, a conjugation table and translated
  examples. The drill follows, with the explanation one click away.
- **Conjugation drills in context**: every lesson has a theme (kitchen, travel, a wedding...) and complete
  sentences to fill in, translated after each answer. The conjugation engine checks the answers (no LLM): the
  feedback tells a missing accent from another person or tense of the same verb, and names a missing
  reflexive pronoun.
- **Spaced repetition**: a daily review brings back the tenses and persons of past lessons shortly before they
  would be forgotten, missed verbs first. The schedule comes from the FSRS-6 memory model, replayed over all
  recorded answers.
- **Writing practice** (optional, needs Ollama): after a drill the learner writes three sentences on the theme of
  the lesson. A local model corrects them and explains in Romanian; the conjugation engine checks the verb forms
  and marks doubtful corrections. Sentences and mistakes are saved, with an overview by category.
- **Progress**: lessons today, the 14-day average, active days in the last 28, an estimate of the hours to the
  target, the needed and the recent pace ("on track" or "behind"), and practice per DELE grading group.
- **Conjugation engine** (`dev.hablandoespanol.conjugation`): deterministic conjugation of Spanish verbs
  for all tenses and moods up to B2, including Castilian `vosotros` forms, pronominal verbs and current
  (2010) RAE orthography. The verb catalog (`src/main/resources/conjugation/verbs.yaml`) lists 580+ verbs;
  unknown verbs are conjugated as regular verbs and flagged with `Paradigm.inCatalog() == false`.

```java
var engine = new ConjugationEngine();            // or inject the Spring bean
engine.form("ir", Tense.PRETERITE, Person.VOSOTROS).text();                  // "fuisteis"
engine.form("sentarse", Tense.IMPERATIVE_AFFIRMATIVE, Person.VOSOTROS).text(); // "sentaos"
engine.paradigm("reír").form(Tense.PRETERITE, Person.EL).text();            // "rio"
```

The user interface is in Romanian. Planned changes are tracked with [OpenSpec](https://openspec.dev/) under
`openspec/`.

## Requirements

- Java 25
- Maven 3.8+
- Podman (with `podman-compose`) or Docker, for the database and the database tests
- Optional: [Ollama](https://ollama.com/) with `gemma4:26b` (18.7 GB), for the correction of written sentences

## Build and test

```bash
mvn verify
```

Database tests use [Testcontainers](https://testcontainers.com/), which needs a container engine. With rootless
**Podman** it works without configuration as long as the Podman socket is running
(`systemctl --user enable --now podman.socket`): Testcontainers finds `$XDG_RUNTIME_DIR/podman/podman.sock`
on its own, Ryuk (its clean-up container) included. Docker works too.

## Running locally

The application needs PostgreSQL with the pgvector extension, defined in `compose.yaml`:

```bash
podman-compose up -d        # or: docker compose up -d
mvn spring-boot:run
```

Then open http://localhost:8080: on an empty installation it asks you to create a profile; afterwards it shows
the "who is learning today?" screen. Data is kept in the `hablando-pgdata` volume; `podman-compose down` stops
the database without deleting it.

Corrections need a running Ollama and the model (`ollama pull gemma4:26b`). Without them everything else works, and
written sentences are saved to be corrected later. The address, model and timeout are under `hablando.writing` in
`application.yaml`. The build accepts only a model and instructions that were measured with the
[benchmark](docs/technical-decisions/ai/local-model-benchmark.md).

The study-hour estimates per level step can be changed under `hablando.progress.level-hours` in
`application.yaml` (defaults: 100 h A1→A2, 200 h for each later step; one lesson counts as 30 minutes).

Spring Boot's automatic Docker Compose support is not used: it calls the `docker` command, which a Podman-only
machine does not have. The database is started explicitly instead, and the application connects to it with the
plain `spring.datasource` settings in `application.yaml`.

## Project layout

One Maven project organised as a [Spring Modulith](https://spring.io/projects/spring-modulith) application. Each
direct sub-package of `dev.hablandoespanol` is an application module; its public API is the module's root
package, and `internal` sub-packages are private to the module. `ModularityTests` enforces this.

| Module | What it does | Depends on |
|---|---|---|
| `conjugation` | Conjugation engine and verb catalog | – |
| `dele` | Structure of the DELE B1, B2 and C1 exams, pass rule | – |
| `profile` | Learner profiles, `CurrentProfile` (session today, login later) | – |
| `curriculum` | Lesson skeleton, explanations and sentences; next lesson, starting point | conjugation, dele, profile |
| `drills` | Drill generation and answer checking; publishes `AnswerChecked`, `DrillFinished` | conjugation, curriculum, profile |
| `progress` | Records sessions and answers from the drill events; statistics | conjugation, curriculum, dele, drills, profile |
| `review` | Spaced repetition: FSRS schedule from the recorded answers, daily review, verbs to watch | conjugation, curriculum, drills, profile, progress |
| `writing` | Sentences written by the learner: correction by a local model, checks, saved mistakes | conjugation, curriculum, profile |
| `web` | Layout, profile chooser, lessons page, the interceptor for learner pages | curriculum, profile, progress, review |

Modules talk through events where one only reports what happened (drills → progress), recorded in the Spring
Modulith event publication registry. Each module owns its tables (`src/main/resources/db/migration`, Flyway).

The review schedule implements the published [FSRS](https://github.com/open-spaced-repetition) formulas with their
default parameters; its tests compare it with values from the reference Python package.

Content files, written for this project and validated at startup (a broken file stops the application and fails
the build):

- `src/main/resources/conjugation/verbs.yaml`: the verb catalog.
- `src/main/resources/dele/dele-structure.yaml`: the DELE exams, every entry with its source and whether it was
  verified against an official Instituto Cervantes document (the official site was in maintenance when it was
  written; `DeleStructureFileTest#printsUnverifiedEntries` lists what is left to check). Task descriptions are
  our own; no official exam material is reproduced.
- `src/main/resources/curriculum/a2-b1.yaml`: the lessons, following the order of the Instituto Cervantes
  *Plan Curricular* inventories for A2 and B1, in our own words.
- `src/main/resources/curriculum/explanations.yaml`: the explanation of each lesson. Table forms come from the
  conjugation engine, and the verb forms marked in the examples are checked against it.
- `src/main/resources/curriculum/sentences-a2.yaml`, `sentences-b1.yaml`: the theme and the 24 drill sentences of
  each lesson, with translations. The format is described at the top of the first file.
- `src/main/resources/messages.properties`: all Romanian user interface texts.

`docs/technical-decisions/` explains the algorithms and technology choices, one page per challenge, in Open Knowledge
Format: start with its [index](docs/technical-decisions/index.md).

`openspec/` holds the specifications (`specs/`) and the in-flight changes (`changes/`).

## Third-party material (not in the repository)

No third-party copyrighted files are committed. Two kinds are useful locally, **for personal use only**:

- **Reference verb data:** Fred Jehle's Conjugated Spanish Verb Database (JSON version by
  [miko3k/verbos](https://github.com/miko3k/verbos), CC BY-NC-SA 3.0). Get it with
  `scripts/fetch-reference-data.sh`; without it, `ReferenceAgreementTest` is skipped.
- **OpenSpec skills** for Claude Code (MIT, Fission AI): `openspec init --tools claude --scope project`.

Full instructions, attribution and licenses: [docs/third-party-material.md](docs/third-party-material.md).

## Language conventions

- Code, comments, commit messages, documentation and OpenSpec artifacts: **English**.
- Learner-facing content (UI texts, grammar explanation sheets): **Romanian**, through localization files.
- Learning material (sentences, dialogues, conjugations): **Spanish**, Castilian variety by default.

## License

[MIT](LICENSE), for everything in this repository. The third-party material described above is not part of the
repository and keeps its own licenses.
