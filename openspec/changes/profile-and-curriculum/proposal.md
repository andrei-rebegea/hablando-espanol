# Proposal

## Why

The conjugation engine exists, but nobody can learn with it yet: there is no learner, no plan, and no way to tell whether daily practice is enough to reach a goal. This change turns the project into a usable daily tool for the A2 → B1 stretch, the first leg of the path to DELE B2. It does that without an LLM: the lessons follow a fixed skeleton, and exercises come from the deterministic engine. It also sets up the shared foundations (persistence, web UI, learner context, DELE model) that every later module needs.

## What Changes

- **Learner profiles without login.** A "who is learning today?" screen to create, choose and edit profiles on one installation. A profile holds a display name, a self-assessed current level (A1, A2, B1, B2), a target level (B1, B2 or C1, above the current level) with a target date, and a "Castilian Spanish with vosotros" option, on by default.
- **A current-profile abstraction.** All learner data is stored per profile, and application code gets the active profile from one place. The choice is kept in the web session for now. A later change can add accounts and login (one account per profile) without migrating data.
- **DELE exam structure as data.** A model of the DELE B1, B2 and C1 exams: tests (pruebas), tasks (tareas), skills, durations, grading groups and the pass rule (60/100, at least 30 per group, groups do not compensate). Every entry records its source and whether it was verified against an official Instituto Cervantes document. Entries that could not be verified (the official site is being rebuilt) are marked unverified.
- **A fixed curriculum skeleton, A2 → B1.** An ordered sequence of 30-minute lessons. Each lesson defines its grammar target (tenses and persons, linked to the conjugation engine), its verbs, the skill it practises and, where relevant, the DELE task type it resembles. Written by us from the level inventory of the Instituto Cervantes Plan Curricular, in our own words. The format allows adding A1 and B1 → B2 later as separate changes.
- **Conjugation drills in every lesson.** Fill-in-the-verb exercises generated from the lesson's grammar target and verbs, checked against the conjugation engine. They give feedback that separates a wrong form from a missing accent mark, and skip `vosotros` when the profile has the Castilian option off.
- **Progress tracking.** Finished lessons and drill answers are recorded. The profile page shows lessons per day, consistency (active days over recent weeks), and whether the learner is on track to reach the target by the target date. There is no daily minimum or maximum number of lessons.
- **Foundations:** PostgreSQL with pgvector (run with Podman, no system install), database migrations, and a server-rendered web UI (Thymeleaf + htmx). The UI is in Romanian, through localization files.

Out of scope (later changes):
- LLM-generated content (sentences, dialogues, corrections), RAG, voice, and the MCP server.
- Accounts and login.
- Curriculum content for A1 and for B1 → B2, and DELE mock exams.
- Spaced repetition scheduling (FSRS). Drill answers are recorded so it can be built on them later.

## Capabilities

### New Capabilities
- `learner-profiles`: creating, choosing and editing learner profiles, their levels, target and Castilian option, and resolving the current profile.
- `dele-exam-structure`: the data model of the DELE B1, B2 and C1 exams, with sources and verification status, and the pass rule per grading group.
- `curriculum`: the ordered lesson skeleton per level range, each lesson's grammar target, verbs, skill and DELE task tags.
- `conjugation-drills`: generating verb exercises from a lesson and checking answers against the conjugation engine.
- `learning-progress`: recording finished lessons and answers, and computing lessons per day, consistency and on-track status for a profile.

### Modified Capabilities
<!-- None: the conjugation engine is used as is, through its public API. -->

## Impact

- New Spring Modulith modules: `profile`, `dele`, `curriculum`, `drills`, `progress`, plus a shared web layer. They depend on the `conjugation` module's public API only.
- New runtime dependencies: Spring Web, Thymeleaf, htmx (as a static asset), Spring Data JDBC or JPA, Flyway, the PostgreSQL driver. Testcontainers for tests.
- New local infrastructure: a PostgreSQL + pgvector container started with Podman. Whether Spring Boot's Docker Compose support and Testcontainers work with Podman on this machine is checked by a small technical spike task.
- New content files, all original: the DELE structure and the A2 → B1 curriculum skeleton. No official exam material (model exams, texts, recordings) is copied or committed.
