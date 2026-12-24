# Development guide

How to build, configure and change Hablando Español. For what it is and why, see the [README](../README.md) and the
[technical decisions](technical-decisions/index.md).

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

The same build runs on GitHub for every push to `main` and every pull request
([workflow](../.github/workflows/build.yml)). Two tests are skipped there: the comparison with the reference verb data,
which is kept local (see [below](#third-party-material-not-in-the-repository)), and the model benchmark, which runs only
on request.

## Running locally

The application needs PostgreSQL with the pgvector extension, defined in `compose.yaml`:

```bash
podman-compose up -d        # or: docker compose up -d
mvn spring-boot:run
```

Then open http://localhost:8080: on an empty installation it asks you to create a profile; afterwards it shows
the "who is learning today?" screen. Data is kept in the `hablando-pgdata` volume; `podman-compose down` stops
the database without deleting it.

Corrections and answers to grammar questions need a running Ollama and the model (`ollama pull gemma4:26b`). Without
them everything else works, and sentences and questions are saved for later. The address and the timeout are under
`hablando.ollama` in `application.yaml` (the address was `hablando.writing.url` before), the models under
`hablando.writing` and `hablando.questions`. The build accepts only models and instructions that were measured, for
[corrections](technical-decisions/ai/local-model-benchmark.md) and for
[answers](technical-decisions/ai/lessons-in-context.md).

The study-hour estimates per level step can be changed under `hablando.progress.level-hours` in
`application.yaml` (defaults: 100 h A1→A2, 200 h for each later step; one lesson counts as 30 minutes).

Spring Boot's automatic Docker Compose support is not used: it calls the `docker` command, which a Podman-only
machine does not have. The database is started explicitly instead, and the application connects to it with the
plain `spring.datasource` settings in `application.yaml`.

## Connecting an AI assistant (MCP)

While the application runs, assistants on the same computer can use it at `http://localhost:8080/mcp`. For Claude Code,
with the name of your profile:

```bash
claude mcp add --transport http hablando http://localhost:8080/mcp --header "X-Learner: Elena"
```

This applies to the folder where you run it; add `--scope user` for all folders. `claude mcp list` shows whether it is
connected. A name with letters outside ASCII is percent-encoded: `%C8%98tefan` for *Ștefan*. Without the header, verbs and
lessons still work, but not the learner's mistakes.

Then ask a question about a verb, or start the exercises with `/mcp__hablando__practise_my_mistakes`.

- **Privacy:** an assistant with a cloud model sends what it reads, including the learner's sentences, to that model.
- **Read-only and local:** nothing can be changed through MCP, and other devices are refused.
- **Switching it off:** set `spring.ai.mcp.server.enabled` to `false` in `application.yaml`.
- **Older clients:** the server speaks the 2026-07-28 revision of MCP. For clients that know only earlier ones, set
  `spring.ai.mcp.server.protocol` to `STREAMABLE`; this setting is not covered by the tests.

The reasons are in [An MCP server for AI assistants](technical-decisions/ai/mcp-server.md).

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
| `llm` | Connection to the local models in Ollama | – |
| `writing` | Sentences written by the learner: correction by a local model, checks, saved mistakes | conjugation, curriculum, llm, profile |
| `questions` | Grammar questions answered from the lessons by a local model, with sources and checked verb forms | conjugation, curriculum, llm, profile |
| `mcp` | MCP server for AI assistants: verb tools, mistakes, lessons, a practice prompt | conjugation, curriculum, profile, review, writing |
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
Format: start with its [index](technical-decisions/index.md).

`openspec/` holds the specifications (`specs/`) and the in-flight changes (`changes/`).

## The conjugation engine as a library

The engine (`dev.hablandoespanol.conjugation`) conjugates Spanish verbs with rules,
for all tenses and moods up to B2, including Castilian `vosotros` forms, pronominal verbs and current
(2010) RAE orthography. The verb catalog (`src/main/resources/conjugation/verbs.yaml`) lists 580+ verbs;
unknown verbs are conjugated as regular verbs and flagged with `Paradigm.inCatalog() == false`.

```java
var engine = new ConjugationEngine();            // or inject the Spring bean
engine.form("ir", Tense.PRETERITE, Person.VOSOTROS).text();                  // "fuisteis"
engine.form("sentarse", Tense.IMPERATIVE_AFFIRMATIVE, Person.VOSOTROS).text(); // "sentaos"
engine.paradigm("reír").form(Tense.PRETERITE, Person.EL).text();            // "rio"
```

## README screenshots

The screenshots show an invented learner in a temporary installation. After `mvn package`, take them again with:

```bash
scripts/take-screenshots.py target/hablando-espanol-0.1.0-SNAPSHOT.jar
```

It needs Python 3, Podman, Google Chrome, and Ollama with the model.

## Third-party material (not in the repository)

No third-party copyrighted files are committed. Two kinds are useful locally, **for personal use only**:

- **Reference verb data:** Fred Jehle's Conjugated Spanish Verb Database (JSON version by
  [miko3k/verbos](https://github.com/miko3k/verbos), CC BY-NC-SA 3.0). Get it with
  `scripts/fetch-reference-data.sh`; without it, `ReferenceAgreementTest` is skipped.
- **OpenSpec skills** for Claude Code (MIT, Fission AI): `openspec init --tools claude --scope project`.

Full instructions, attribution and licenses: [third-party-material.md](third-party-material.md).

## Language conventions

- Code, comments, commit messages, documentation and OpenSpec artifacts: **English**.
- Learner-facing content (UI texts, grammar explanation sheets): **Romanian**, through localization files.
- Learning material (sentences, dialogues, conjugations): **Spanish**, Castilian variety by default.
