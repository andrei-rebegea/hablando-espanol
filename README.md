# Hablando Español

[![Build](https://github.com/andrei-rebegea/hablando-espanol/actions/workflows/build.yml/badge.svg)](https://github.com/andrei-rebegea/hablando-espanol/actions/workflows/build.yml)

A web application for learning the Spanish of Spain, built for Romanian speakers. It runs entirely on the learner's own
computer, including the language model that corrects their writing and answers their questions.

**Java 25 · Spring Boot 4 · Spring Modulith · Spring AI · Ollama · MCP · PostgreSQL · htmx · Testcontainers**

![Writing practice: a sentence with two corrections, a warning about an invented verb form, and a correct sentence](docs/images/writing.png)

**Writing practice.** The model corrected the first sentence (*es → está*, *un → una*), and the conjugation engine confirmed
the new verb form. The model accepted the second sentence, but the engine warns that *dormieron* does not exist. The
interface is in Romanian, the language of its learners.

## What it does

- **46 lessons from A2 to B1**, each with an explanation, a theme and sentences to complete.
- **Exact feedback:** a missing accent is told apart from another person, another tense or a wrong form.
- **Spaced repetition** brings back what the learner is about to forget, missed verbs first.
- **Writing practice** with corrections and explanations from a local language model, checked by code.
- **Grammar questions** answered from the lessons, with links to them and every verb form explained by the conjugation
  engine. If the lessons have no answer, it says so.
- **An MCP server** lets an AI assistant check verb forms, read the lessons and practise the learner's own mistakes.
- **Progress** towards a target level and date, for several learners on one computer.

| Drill | Lesson | Progress |
|---|---|---|
| ![Drill with feedback on accents and a translation after each answer](docs/images/drill.png) | ![Lesson with the rules, examples and a conjugation table](docs/images/lesson.png) | ![Progress page comparing the pace needed for the target date with the recent pace](docs/images/progress.png) |

## Decisions worth reading

Each links to a short page with the reasons, the rejected alternatives and the code.

- **[The model proposes, code decides.](docs/technical-decisions/ai/checked-corrections.md)** A learner cannot tell a
  wrong correction from a right one. So code finds what the model changed, checks the verb forms, and marks what is
  confirmed, uncertain or unchecked.
- **[The model was chosen by measuring.](docs/technical-decisions/ai/local-model-benchmark.md)** Ten local models
  corrected the same sentences, with the limits fixed in advance. With the instructions used in the application, the
  chosen one fixed 72 of 75 mistakes and left all 45 correct sentences unchanged. The build fails if the application is
  set to a model or instructions that were not measured.
- **[RAG was measured, and the simpler approach won.](docs/technical-decisions/ai/lessons-in-context.md)** Twenty
  searches were compared, then answers with and without them. The lessons are short enough to give the model all of them,
  and that beat retrieval.
- **[An MCP server that gives facts, not control.](docs/technical-decisions/ai/mcp-server.md)** It is read-only, answers
  only programs on the same computer, and takes the learner from the connection, so the model cannot choose whose data it
  reads.
- **[A rule-based conjugation engine](docs/technical-decisions/algorithms/conjugation-engine.md)** generates every verb
  form from rules and a catalog of 580+ verbs. It was
  [compared with an independent database](docs/technical-decisions/quality/reference-oracle.md) on 65,150 forms, and
  every difference is explained.
- **[Spaced repetition with FSRS](docs/technical-decisions/algorithms/spaced-repetition.md)**, implemented from the
  published formulas and tested against the reference Python package. The schedule is replayed from the recorded answers
  instead of stored.
- **[One application, enforced modules.](docs/technical-decisions/architecture/modular-monolith.md)** A test fails the
  build when a module uses another's internals.

[All decisions](docs/technical-decisions/index.md)

## How it was built

This project is also an exercise in working with an AI assistant without giving up control of the result.

- **Andrei Rebegea** sets the goals and constraints, chooses between the proposed options, and tests the application by
  learning Spanish with it.
- **Claude Code** proposes designs and writes most of the code, the content and the documentation. Its commits say so.
- **Every feature starts from a written specification** ([current](openspec/specs), [past changes](openspec/changes/archive))
  and ends with passing tests. Where possible, the checks come from outside the assistant: a reference database, a
  reference implementation, the real database. [More about the process](docs/technical-decisions/process/spec-driven-development.md)

**Known limits.** The Spanish sentences, the test sentences of the benchmark and the accepted corrections were written by
the AI assistant and have not been reviewed by a native speaker. Sentences with several mistakes were not measured. The
comparison with the verb database runs only on the development computer, because of the database's licence. The automated
tests on GitHub skip it, so the green "Build" label at the top of this page does not include it.
An answer to a grammar question can contain the right facts and still a false sentence; the page says so and shows the
sources.

**Planned, not built yet:** practice for the DELE exams.

## Try it

You need Java 25, Maven, and Podman or Docker.

```bash
podman-compose up -d        # or: docker compose up -d
mvn spring-boot:run
```

Open http://localhost:8080 and create a profile. For corrections, also install [Ollama](https://ollama.com/) and run
`ollama pull gemma4:26b` (18.7 GB); everything else works without it.

To use it from an AI assistant, see [connecting an assistant](docs/development.md#connecting-an-ai-assistant-mcp). An
assistant with a cloud model sends what it reads, including the learner's sentences, to that model. Without one, nothing
the learner writes leaves the computer.

The [development guide](docs/development.md) covers tests, configuration and the project layout.

## License

[MIT](LICENSE), for everything in this repository. [Third-party material](docs/third-party-material.md) is not part of
it and keeps its own licenses.
