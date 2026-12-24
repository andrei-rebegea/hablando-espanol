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
| Correcting free text | a local LLM, [checked by code](checked-corrections.md) | open-ended |
| Grammar questions | a local LLM with the lessons and the engine ([measured](lessons-in-context.md), not built) | open-ended, but the facts are in the lessons |
| Dialogue | a local LLM (planned) | open-ended |

The application's own models run locally through Ollama: the learner's data stays on the computer and there is no cost per request. Data leaves only if a person connects an assistant that uses a cloud model.

## State

One feature uses an LLM: learners write sentences and `gemma4:26b` corrects them. The model was chosen with a [benchmark](local-model-benchmark.md). With the instructions the application uses, it left all 45 correct sentences unchanged and fixed 72 of 75 mistakes. **RAG is not in the application.** An experiment showed that a model can answer grammar questions with [all lessons in one request](lessons-in-context.md), without a search. That feature is not built yet.

The same idea works in the other direction: through an [MCP server](mcp-server.md), an outside assistant can check verb forms with the engine instead of relying on memory.

The benchmark also showed where checks are needed. The model accepted a verb form that does not exist, which the conjugation engine now catches. It named a tense wrongly in an explanation, so tense names now come from the engine. A missing personal *a* that the model overlooks is still caught by nothing.

## Trade-offs

More code to write than with a prompt. In return the core works offline, gives the same answer every time and can be tested.
