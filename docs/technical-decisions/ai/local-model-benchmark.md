---
type: Technical Decision
title: "Choosing a local model by measuring it"
description: "Ten local models corrected the same Spanish sentences; gemma4:26b was chosen for accuracy without wrong corrections at about 1.5 seconds per answer."
tags: [llm, ollama, spring-ai, evaluation, prompt]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T17:00:00Z" }
---

# Choosing a local model by measuring it

## Challenge

The application should correct sentences written by a Romanian speaker who learns Spanish. That learner cannot tell a wrong correction from a right one, so a model has to show that it is reliable before it gets near them. It also has to run on a home computer: 16 GB of graphics memory and 93 GB of RAM.

## Decision

Use **`gemma4:26b`** through Ollama, without thinking. The model was chosen with version 3 of the instructions; the [writing practice](checked-corrections.md) uses version 5, which was measured the same way.

## How it was measured

- **80 sentences** written for this project: 50 with one typical mistake each, in eight categories, and 30 correct ones.
- **Limits fixed before the first run:** at most 1 of 30 correct sentences changed, at least 80% of mistakes fixed, a median of at most 10 seconds.
- **No LLM as judge.** Answers are compared with accepted corrections, and the [conjugation engine](../algorithms/conjugation-engine.md) checks the verb forms in the test set. Good corrections that were not listed are added after a review, with a reason, and every run is scored again.
- **40 more sentences**, written before the instructions were tuned and never used for tuning, check that an improvement is real.

## Results

Runs of at most 5 minutes with version 3 of the instructions, on the 80 sentences:

| Model | Total time | Size | Fixed | Correct sentences changed | Median | Meets the limits |
|---|---|---|---|---|---|---|
| gemma4:e2b | 0.7 min | 4.6 GB | 42/50 | 3/30 | 0.6 s | no |
| **gemma4:26b** | **1.9 min** | 18.7 GB | **49/50** | **0/30** | 1.6 s | **yes** |
| gpt-oss:20b (low thinking) | 2.0 min | 13.8 GB | 34/50 | 3/30 | 1.3 s | no |
| qwen3.5:9b | 2.1 min | 6.6 GB | 45/50 | 1/30 | 1.8 s | yes |
| qwen3:14b | 3.2 min | 9.3 GB | 39/50 | 1/30 | 2.4 s | no |
| gemma4:12b-it-q8_0 | 4.4 min | 12.8 GB | 48/50 | 0/30 | 3.9 s | yes |
| mistral-small3.2:24b | 4.5 min | 15.2 GB | 47/50 | 0/30 | 4.0 s | yes |

On the 40 new sentences:

| Model | Fixed | Correct sentences changed |
|---|---|---|
| **gemma4:26b** | **24/25** | **0/15** |
| qwen3.5:9b | 23/25 | 0/15 |
| gemma4:12b-it-q8_0 | 23/25 | 0/15 |
| mistral-small3.2:24b | 22/25 | 1/15 |

All runs, including the earlier instructions and the slower models, are in the [report](../../../src/test/resources/benchmark/results/report.md) and the [report on the new sentences](../../../src/test/resources/benchmark/results/corrections-new/report.md).

### The version in the application

The writing practice also needs the kind of each mistake, so version 5 adds a category to the answer and asks the model not to name tenses. A new field can change the results, so the rule for accepting it was fixed before the run: meet the limits, change no correct sentence, and fix at most one sentence fewer than version 3 on each set.

| `gemma4:26b` | Fixed, 80 sentences | Fixed, 40 new | Correct sentences changed |
|---|---|---|---|
| Version 3 | 49/50 | 24/25 | 0/45 |
| **Version 5** | **49/50** | **23/25** | **0/45** |

It was accepted. A test fails the build when the application is set to a model or instructions without stored results.

### Explanations in Romanian

A native Romanian speaker compared eight pairs of explanations from the two Gemma models without knowing which model wrote which. The 12B model was preferred three times, the 26B model twice, and three pairs were equal, so clarity does not separate them.

Truth was judged separately, by the AI assistant. Both models called the simple past *jugué* a "perfect", which is misleading. The 12B model also gave a partly wrong rule for *se lo*. The application therefore takes the names of tenses from the conjugation engine, not from the model.

## What was learned

- **A checklist beat more thinking time.** Listing what to check before calling a sentence correct raised `gemma4:26b` from 45 to 49 of 50, and from 22 to 24 of 25 on the new sentences, at almost no cost. With high thinking and the old instructions it reached 48, but took 10.6 minutes instead of 1.9.
- **The order of the JSON fields matters.** The first full run did not fix the order, so some models could write the explanation before the correction. The run was discarded. The order is now fixed and tested.
- **A forced format can switch thinking off.** In a short check, Mistral 5 Nano stopped thinking when the JSON format was forced. Its poor result with high thinking says little about the model.
- **Size is not speed.** `gemma4:26b` is larger than the graphics memory, but it is a mixture of experts and uses few parameters per word. It was more than twice as fast as the smaller, dense 12B model.

## Alternatives rejected

- **`gemma4:31b`:** 49 of 50 with the old instructions, but 9.1 minutes and one correct sentence changed.
- **`qwen4:35b-a3b` and `mistral-5-nano:95b-a7b`:** 37 and 53 GB. Without high thinking they missed the limits; with it they took more than 5 minutes.
- **`qwen3.5:9b`:** meets the limits at a third of the size, so it is the candidate for a smaller computer. It once put Chinese characters into a correct sentence, and some explanations came out in Spanish.
- **An LLM as judge:** it could share the blind spots of the models it judges.

## Trade-offs

- 120 sentences can reject a bad model, but they cannot rank good ones that are one or two sentences apart.
- The AI assistant wrote the sentences, the accepted corrections and the review. A native Spanish speaker should check them before the numbers are used as more than an internal decision.
- Runs were not repeated, so stability was not measured.
- The chosen model still misses mistakes: it accepted *dormieron* (for *durmieron*) and *¿Conoces mi novia?* (without the personal *a*). The conjugation engine [catches the first kind](checked-corrections.md), not the second.
- Each wrong test sentence has one mistake. Sentences with several mistakes were not measured.

## Licences

The seven models in the first table and `qwen4:35b-a3b` use Apache 2.0. `mistral-5-nano` has its own open-weight licence with extra conditions. Models are never stored in this repository.

## In the code

- [Instructions](../../../src/main/java/dev/hablandoespanol/writing/internal/Instructions.java) and [Ollama client](../../../src/main/java/dev/hablandoespanol/writing/internal/OllamaClient.java), shared by the application and the benchmark
- [Benchmark](../../../src/test/java/dev/hablandoespanol/benchmark/OllamaCorrector.java) and [earlier instructions](../../../src/test/java/dev/hablandoespanol/benchmark/TriedInstructions.java), in the test sources, run only on request
- [ApplicationModelTest](../../../src/test/java/dev/hablandoespanol/benchmark/ApplicationModelTest.java), the check that the application uses a measured combination
- [Scoring](../../../src/test/java/dev/hablandoespanol/benchmark/Scorer.java) and [its tests](../../../src/test/java/dev/hablandoespanol/benchmark/ScoringTest.java), part of every build
- [Test set](../../../src/test/resources/benchmark/corrections.yaml) and [new sentences](../../../src/test/resources/benchmark/corrections-new.yaml)
