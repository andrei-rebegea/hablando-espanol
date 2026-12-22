# Hablando Español

A local application for learning Spanish from Spain (Castilian), built for native Romanian speakers.
It focuses on verbs in context, daily 30-minute lessons, spaced repetition of past lessons and
preparation for the DELE exams (B1–C1). All AI features run locally (Ollama), with no external APIs.

The project is also a portfolio piece: Spring Boot, Spring Modulith, Spring AI, RAG and an MCP server.

## Status

Under construction. Implemented so far:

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

Planned changes are tracked with [OpenSpec](https://openspec.dev/) under `openspec/`.

## Requirements

- Java 25
- Maven 3.8+
- Podman (with `podman-compose`) or Docker, for the database and the database tests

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

Then open http://localhost:8080. Data is kept in the `hablando-pgdata` volume; `podman-compose down` stops the
database without deleting it.

Spring Boot's automatic Docker Compose support is not used: it calls the `docker` command, which a Podman-only
machine does not have. The database is started explicitly instead, and the application connects to it with the
plain `spring.datasource` settings in `application.yaml`.

## Project layout

- One Maven project organised as a [Spring Modulith](https://spring.io/projects/spring-modulith) application.
  Each direct sub-package of `dev.hablandoespanol` is an application module; its public API is the module's
  root package, and `internal` sub-packages are private to the module. `ModularityTests` enforces this.
- `openspec/`: specifications (`specs/`) and in-flight changes (`changes/`).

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
