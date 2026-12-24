---
type: Technical Decision
title: "One application, enforced modules"
description: "One Maven project with Spring Modulith modules whose boundaries are checked by a test."
tags: [spring-modulith, architecture]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# One application, enforced modules

## Challenge

The project will grow (AI tutor, voice) but runs on one computer for a few people. It needs clear boundaries without the cost of running several services.

## Decision

One Spring Boot application. Each package directly under `dev.hablandoespanol` is a Spring Modulith module: its root package is the public API, and `internal` is private. A test fails the build when a module uses another's internals or when dependencies form a cycle.

## How it works

```
web -------> review, progress, curriculum, profile
mcp -------> review, writing, curriculum, profile, conjugation
writing ---> curriculum, profile, conjugation
review ----> progress, drills, curriculum, profile, conjugation
progress --> drills, curriculum, dele, profile, conjugation
drills ----> curriculum, conjugation, profile
curriculum > conjugation, dele, profile
conjugation, dele, profile: no dependencies
```

Dependencies are kept one-way by passing data in. The curriculum finds the next lesson from a set of finished lesson ids given by the caller, so it never depends on progress.

The boundaries were useful when reviews were added: `review` needed to run drills, so part of `drills` had to become public API on purpose. The test makes that a visible decision.

## Alternatives considered

- **Several Maven modules.** More build configuration for the same boundaries. Modules can still be split later.
- **Microservices.** No scaling or team reason for them here.

## Code and tests

- [ModularityTests](../../../src/test/java/dev/hablandoespanol/ModularityTests.java)
- Modules also communicate through [events](module-events.md)
