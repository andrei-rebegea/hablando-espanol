---
type: Algorithm
title: "Spaced repetition with FSRS"
description: "A memory model decides when each tense and person comes back; the schedule is replayed from recorded answers instead of stored."
tags: [fsrs, learning, memory-model]
sources:
  - id: fsrs
    title: "Free Spaced Repetition Scheduler"
    resource: https://github.com/open-spaced-repetition
  - id: py-fsrs
    title: "fsrs, the reference Python package (6.3.4)"
    resource: https://pypi.org/project/fsrs/
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Spaced repetition with FSRS

## Challenge

Learners forget finished lessons, and mistakes are not spread evenly. The review should bring back what is about to be forgotten, and the verbs that were missed.

## Decision

- **Model:** FSRS-6[^fsrs] with its default parameters and a 90% retention target, implemented here from the published formulas.
- **What is scheduled:** a lesson + tense + person, for example "e > ie, presente, *vosotros*". Verbs that were missed are remembered inside it.
- **No schedule table:** the state is calculated by replaying the recorded answers.

## How it works

Each card has a *stability* (days until the chance of remembering drops to 90%) and a *difficulty* from 1 to 10. With *t* days since the last answer, the chance of remembering is:

```
R = (1 + factor * t / stability) ^ -0.1542      factor = 0.9 ^ (1 / -0.1542) - 1
```

A correct answer raises the stability more when R was already low, so reviewing just before forgetting is worth the most. A form always answered correctly on time comes back after 2, 11, 46 and 163 days.

| [Classified answer](answer-classification.md) | FSRS rating |
|---|---|
| Correct | Good |
| Only accents wrong | Hard |
| Another form, or wrong | Again |

A review takes at most 15 exercises, starting with the lowest R. A due card asks for every verb whose latest answer was missed. If there is none, it asks for the verb not seen for the longest time.

## Alternatives considered

- **One card per form.** More than a thousand cards, and learners would memorise sentences rather than rules.
- **One card per tense and person.** It mixes *habláis* with *sois*.
- **A stored schedule.** Faster to read, but it needs a migration for old answers and for every change of parameters. Replaying applies any change to the whole history, and the number of answers per learner is small.

## Trade-offs

- The default parameters come from flashcards, not from conjugation. They can be fitted once there are enough answers.
- A missed verb usually returns in the same sentence, because most verbs have one sentence per person in a lesson.

## Code and tests

- [Fsrs](../../../src/main/java/dev/hablandoespanol/review/internal/Fsrs.java), [ReviewCard](../../../src/main/java/dev/hablandoespanol/review/internal/ReviewCard.java), [ReviewPlan](../../../src/main/java/dev/hablandoespanol/review/internal/ReviewPlan.java)
- [FsrsTest](../../../src/test/java/dev/hablandoespanol/review/internal/FsrsTest.java) compares stability, difficulty and interval, to six decimals, with values produced by the reference Python package[^py-fsrs]
- [ReviewPlanTest](../../../src/test/java/dev/hablandoespanol/review/internal/ReviewPlanTest.java) covers the choice of verbs

[^fsrs]: Free Spaced Repetition Scheduler, open-spaced-repetition project
[^py-fsrs]: fsrs 6.3.4 on PyPI
