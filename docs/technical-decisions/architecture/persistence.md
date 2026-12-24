---
type: Technical Decision
title: "PostgreSQL with Spring Data JDBC"
description: "PostgreSQL from the start with pgvector available for vector search, plain SQL migrations and no ORM session."
tags: [postgresql, pgvector, spring-data-jdbc, flyway]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# PostgreSQL with Spring Data JDBC

## Challenge

The data is small today (profiles, sessions, answers), but retrieval for AI features (RAG) was expected when the database was chosen.

## Decision

- **PostgreSQL with the pgvector image**, so a vector search would not need a second database.
- **Spring Data JDBC**, not JPA: small records, visible SQL, no lazy loading.
- **Flyway** migrations, with each table owned by one module.

## How it works

- Every learner table has a `profile_id` foreign key with `ON DELETE CASCADE`. Deleting a profile cannot leave rows behind.
- There are no passwords yet. Code asks a `CurrentProfile` interface who is learning; today it reads the HTTP session. A login can replace that implementation without changing learner data.
- Recorded answers are kept in full. [Spaced repetition](../algorithms/spaced-repetition.md) was added later without a migration because of this.
- Times are stored with a time zone, and "today" comes from an injected `Clock`, so tests control it.

## Alternatives considered

- **H2 or SQLite.** Simpler to start, but without pgvector, and testing on a different database than the real one hides problems.
- **JPA.** More machinery than these tables need.

## Trade-offs

pgvector is installed but not used. A later [experiment](../ai/lessons-in-context.md) showed that the lessons are short enough to do without a search.

## Code and tests

- [Migrations](../../../src/main/resources/db/migration), [compose.yaml](../../../compose.yaml)
- Tests use [the same database](../quality/real-database-tests.md)
