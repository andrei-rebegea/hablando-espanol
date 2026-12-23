---
type: Algorithm
title: "Written accents from stress rules"
description: "Accents are calculated from syllables and stress, so adding a prefix or a pronoun moves them correctly."
tags: [spanish, rules]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Written accents from stress rules

## Challenge

Accents move when a word grows: *levanta* + *te* is *levántate*, *sentad* + *os* is *sentaos*, and *rio* (he laughed) has had no accent since the 2010 spelling reform, but *sonrió* (he smiled) keeps it. Storing accents inside endings breaks in all these cases.

## Decision

A separate component that knows only the Spanish accent rules. Other steps say which vowel is stressed; it decides whether that vowel needs a mark.

## How it works

1. **Find the vowel groups.** Two strong vowels (*a, e, o*), or a stressed *i/u* beside a strong one, are separate syllables; other neighbouring vowels are one. The *u* in *que*, *gue* and *gui* is silent. Consonants do not matter for accents, so words are not fully syllabified.
2. **Find the stressed vowel**: the marked one, otherwise the last or the second to last syllable, depending on the ending.
3. **After any change, mark it again**:

| Stressed syllable | Mark needed when |
|---|---|
| Last | the word ends in a vowel, *n* or *s* |
| Second to last | it does not |
| Earlier | always |
| *i/u* beside a strong vowel | always (*envío*, *vestíos*) |
| Only syllable | never, except *dé* and *sé* |

## Trade-offs

It covers what conjugation needs, not every Spanish word. Question words, for example, have accents that follow other rules.

## Code and tests

- [Accentuation](../../../src/main/java/dev/hablandoespanol/conjugation/internal/Accentuation.java), [AccentuationTest](../../../src/test/java/dev/hablandoespanol/conjugation/internal/AccentuationTest.java)
- Used by the [conjugation engine](conjugation-engine.md)
