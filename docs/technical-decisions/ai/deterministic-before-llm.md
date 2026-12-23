---
type: Technical Decision
title: "Deterministic code before an LLM"
description: "What has one right answer is computed; language models are kept for open tasks and will be measured before use."
tags: [llm, ollama, rag, evaluation]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Deterministic code before an LLM

## Challenge

This is a language application and a place to work with AI, so using a language model everywhere is tempting. But a learner at A2 cannot tell a wrong correction from a right one, and a confident mistake is worse than no answer.

## Decision

Use an LLM only where the task is open, and check its output with deterministic code where possible.

| Task | Solved by | Why |
|---|---|---|
| Verb forms | [rules](../algorithms/conjugation-engine.md) | one right answer |
| Feedback on a form | [paradigm search](../algorithms/answer-classification.md) | exact and immediate |
| When to review | [FSRS](../algorithms/spaced-repetition.md) | a statistical model, not a language task |
| Correcting free text, dialogue | a local LLM (planned) | open-ended |

Models will run locally through Ollama: the learner's data stays on the computer and there is no cost per request.

## Planned

**No LLM, RAG or MCP code is in the application yet.** The next step is an experiment, not a feature:

1. Give two or three local models about 40 sentences, some with typical mistakes of Romanian speakers and some correct.
2. Measure the mistakes found, the **correct sentences wrongly "corrected"**, and the response time.
3. Check proposed verb forms with the conjugation engine. Prepositions, articles and word order have no such check, so the results there decide what is safe to show.

## Trade-offs

More code to write than with a prompt. In return the core works offline, gives the same answer every time and can be tested.
