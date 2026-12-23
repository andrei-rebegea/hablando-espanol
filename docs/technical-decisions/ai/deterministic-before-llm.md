---
type: Technical Decision
title: "Deterministic code before an LLM"
description: "What has one right answer is computed; language models are kept for open tasks and measured before use."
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

## State

**No LLM, RAG or MCP code is in the application yet.** What exists is a [benchmark of local models](local-model-benchmark.md), which chose `gemma4:26b`. It left every correct sentence unchanged and fixed 73 of 75 mistakes.

It also showed where checks are still needed: the model accepted a verb form that does not exist, which the conjugation engine can catch, and a missing personal *a*, which nothing checks yet. It also named a tense wrongly in an explanation, so tense names should come from the engine.

## Trade-offs

More code to write than with a prompt. In return the core works offline, gives the same answer every time and can be tested.
