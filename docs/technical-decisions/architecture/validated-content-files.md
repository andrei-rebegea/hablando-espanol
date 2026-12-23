---
type: Technical Decision
title: "Learning content as validated files"
description: "Lessons, explanations and 1,104 sentences are text files that are checked against the conjugation engine at startup."
tags: [content, yaml, validation]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Learning content as validated files

## Challenge

The content is large: 46 lessons, each with rules, tables, examples and 24 sentences translated into Romanian. Mistakes in it would be taught as facts.

## Decision

Content lives in YAML files that are validated when the application starts. Any error names the entry and stops the application; a test loads the same files, so it also fails the build.

## How it works

One line is one exercise. The correct form is not in the file, because the [engine](../algorithms/conjugation-engine.md) provides it:

```
person verb [tense] | Spanish sentence with _ | Romanian translation
```

Checks include:

- the verb, tense and person belong to the lesson, and the form exists;
- every verb and person of the lesson has a sentence, and there are at least 15 without *vosotros*;
- verb forms marked in examples are real forms of the lesson's verbs;
- conjugation tables are generated, never typed.

## A problem worth remembering

The first version combined a time marker and a person at random. It produced *Quiero que (yo) vaya*, which is not Spanish: with the same subject it must be *Quiero ir*. Each sentence is now written with a fixed person, which also makes an exact translation possible.

## Alternatives considered

- **Generating sentences with a local LLM.** Rejected for now; see [deterministic before LLM](../ai/deterministic-before-llm.md).
- **Content in the database.** It would need an editor, and changes could not be reviewed in git.

## Trade-offs

Wording and translations cannot be checked automatically. They were written with an LLM and have not been reviewed by a native speaker.

## Code and tests

- [SentenceLoader](../../../src/main/java/dev/hablandoespanol/curriculum/internal/SentenceLoader.java), [ExplanationLoader](../../../src/main/java/dev/hablandoespanol/curriculum/internal/ExplanationLoader.java), [sentences](../../../src/main/resources/curriculum/sentences-a2.yaml), [LessonSentencesTest](../../../src/test/java/dev/hablandoespanol/curriculum/LessonSentencesTest.java)
