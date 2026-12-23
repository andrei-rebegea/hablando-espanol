---
type: Technical Decision
title: "Tests on the real database, without root"
description: "Integration tests run on the same PostgreSQL image as the application, through Testcontainers and rootless Podman."
tags: [testing, testcontainers, podman]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Tests on the real database, without root

## Challenge

Tests should run on the database the application uses, on a machine with Podman, no Docker and no root access for containers.

## Decision

Testcontainers starts the same `pgvector/pgvector:pg18` image used by the application. Rootless Podman works through its user socket, with no extra configuration.

## How it works

- Each Spring test context gets its own container, which lives and dies with it. One failing context cannot take the database away from another.
- Most logic is written as pure functions and tested without Spring or a database: the engine, the FSRS model, the review plan, the statistics.
- Module tests start one module with its dependencies; page tests send real requests through MockMvc; one test covers the whole path from an empty installation to a counted lesson.

## A problem worth remembering

Spring Boot can start the database from the compose file by itself, but it calls the `docker` command, which does not exist here. The database is started with one explicit command instead.

## Code and tests

- [TestcontainersConfiguration](../../../src/test/java/dev/hablandoespanol/TestcontainersConfiguration.java), [EndToEndTest](../../../src/test/java/dev/hablandoespanol/EndToEndTest.java), [compose.yaml](../../../compose.yaml)
- Related: [persistence](../architecture/persistence.md)
