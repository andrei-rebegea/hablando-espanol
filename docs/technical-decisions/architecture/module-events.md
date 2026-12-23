---
type: Technical Decision
title: "Synchronous events between modules"
description: "Drills publish what happened; progress records it after commit, in the same request, with a registry for failures."
tags: [spring-modulith, events, transactions]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Synchronous events between modules

## Challenge

Answering an exercise must record the answer, but drills should not know who uses it. The page shown right after the last answer must already include the finished lesson.

## Decision

`drills` publishes `AnswerChecked` and `DrillFinished`. `progress` listens after the transaction commits, in its own transaction, **synchronously**.

## How it works

Spring Modulith's standard module listener is asynchronous. With it, the lessons page could load before the lesson was saved. The project uses the same combination without `@Async`:

```java
@TransactionalEventListener                              // after the publisher commits
@Transactional(propagation = Propagation.REQUIRES_NEW)   // in its own transaction
@interface SynchronousModuleListener {}
```

Events are stored in Modulith's JDBC publication registry, so an event whose listener fails is not lost.

## Alternatives considered

- **Calling `progress` from `drills`.** It couples practice to statistics, and each new consumer would need another call.
- **Asynchronous listeners.** Faster responses, but the learner could see old data. The work is one insert, so there is little to gain.

## Trade-offs

A slow listener would slow down the answer. A future listener that calls an LLM should be asynchronous.

## Code and tests

- [ProgressRecorder](../../../src/main/java/dev/hablandoespanol/progress/internal/ProgressRecorder.java), [ProgressRecordingTest](../../../src/test/java/dev/hablandoespanol/progress/ProgressRecordingTest.java), [DrillEventsTest](../../../src/test/java/dev/hablandoespanol/drills/internal/DrillEventsTest.java)
