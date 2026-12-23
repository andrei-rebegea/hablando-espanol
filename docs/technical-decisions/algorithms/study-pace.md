---
type: Algorithm
title: "Estimating the pace to an exam date"
description: "A transparent estimate compares the lessons per day a learner needs with the lessons per day they do."
tags: [statistics, dele]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Estimating the pace to an exam date

## Challenge

A learner with a target level and a date wants to know: am I on track?

## Decision

Simple arithmetic with visible inputs, labelled as an estimate.

## How it works

```
needed lessons = study hours between the levels x 2 - lessons already done at or above the current level
needed pace    = needed lessons / days left
recent pace    = lessons in the last 14 days / 14
on track       = recent pace >= needed pace
```

- A lesson counts as 30 minutes. Hours per level step are configurable; the defaults (100 h for A1 to A2, 200 h for each later step) are commonly cited figures, not measurements.
- Lessons below the current level are not counted, because the level step already assumes them.
- Practice is also grouped by the DELE exam's grading groups, to warn about a group with no practice in 28 days.
- The calculation is a pure function of the profile, the sessions and the date, so tests need no database.

## Trade-offs

The estimate is rough, so the page shows both paces and not only the verdict. Reviews are not counted yet.

## Code and tests

- [ProgressCalculator](../../../src/main/java/dev/hablandoespanol/progress/internal/ProgressCalculator.java), [configuration](../../../src/main/resources/application.yaml)
