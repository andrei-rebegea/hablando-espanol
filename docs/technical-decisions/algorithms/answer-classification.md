---
type: Algorithm
title: "Classifying learner answers"
description: "An answer is matched against the whole paradigm of the verb, so feedback says what kind of mistake it is."
tags: [feedback, learning]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Classifying learner answers

## Challenge

"Wrong" teaches little. Writing *hablais* for *habláis*, *fuiste* for *fuisteis* or *levanto* for *me levanto* are three different mistakes.

## Decision

Compare the answer with every form of the same verb and report the kind of mistake. No LLM is involved, so the feedback is immediate and always the same.

## How it works

After ignoring case and extra spaces, the first check that matches decides:

1. **Correct**: any valid variant, so both *hablara* and *hablase*.
2. **Missing pronoun**: the right form without *me, te, se...*; the pronoun is named.
3. **Another form of the verb**: found by searching the verb's paradigm. If several match, the same tense is preferred, then the same person.
4. **Only accents wrong**: equal once accents are removed. The *ñ* is kept, because it is a different letter.
5. **Wrong**.

The order of 3 and 4 matters. *Hablo* for *habló* looks like a missing accent, but it is a real form: present, first person. The learner should hear that.

## Trade-offs

A small typing mistake counts as wrong. Tolerance for typos could hide real conjugation mistakes, which are often one letter apart.

## Code and tests

- [AnswerChecker](../../../src/main/java/dev/hablandoespanol/drills/internal/AnswerChecker.java), [AnswerCheckerTest](../../../src/test/java/dev/hablandoespanol/drills/AnswerCheckerTest.java)
- The classification is the input of [spaced repetition](spaced-repetition.md)
