---
type: Technical Decision
title: "Testing against an independent reference"
description: "The engine is compared with a published database of conjugated verbs, and every difference must be explained."
tags: [testing, oracle, licensing]
sources:
  - id: jehle
    title: "Fred Jehle's Conjugated Spanish Verb Database, JSON version"
    resource: https://github.com/miko3k/verbos
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Testing against an independent reference

## Challenge

An engine that generates thousands of forms cannot be verified with hand-written examples alone.

## Decision

Use an independent source as a test oracle: Fred Jehle's database of more than 600 conjugated verbs[^jehle]. The test compares every form that both sides cover: 65,150 forms.

## How it works

Differences are listed in a reviewed file, each with a reason. The test fails for:

- a difference that is **not listed**;
- a listed difference that **no longer exists**, so the list cannot go stale.

| Accepted differences | Count |
|---|---|
| Mistakes in the reference | 51 |
| Spelling from before the 2010 reform | 17 |
| Both forms accepted, or a different convention | 2 |

## Licence constraint

The database is licensed for non-commercial use, so it is not in the repository. A script downloads a fixed version for local use, and the test is skipped when the data is missing. The engine's [own catalog](../algorithms/conjugation-engine.md) was written separately.

## Trade-offs

A fresh clone skips this test. The specification examples and unit tests always run.

## Code and tests

- [ReferenceAgreementTest](../../../src/test/java/dev/hablandoespanol/conjugation/reference/ReferenceAgreementTest.java), [known discrepancies](../../../src/test/resources/reference/known-discrepancies.yaml), [how to get the data](../../third-party-material.md)

[^jehle]: Fred Jehle's Conjugated Spanish Verb Database, JSON version
