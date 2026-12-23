# Proposal

## Why

Learners only fill in single verb forms; nothing asks them to write a sentence of their own, which the DELE writing test requires. The benchmark showed that `gemma4:26b` corrects learner sentences reliably enough (73 of 75 mistakes fixed, none of 45 correct sentences changed), so the first AI feature can be built on it.

## What Changes

- After the drill of a lesson, an optional writing task: write three sentences on the lesson's theme, using its verbs.
- Each sentence is corrected on its own by the local model, with an explanation in Romanian.
- The conjugation engine checks the verbs in every correction and gives the names of tenses. When it does not agree with the model, the learner sees that the correction is uncertain.
- The engine also catches forms that do not exist but follow the regular pattern, such as *dormieron*, which the model missed.
- Every sentence, its correction and each mistake with its category are saved. A page shows which kinds of mistakes come back most often.
- The learner can report a correction that seems wrong, so real use shows how good the model is.
- Without Ollama, sentences are saved and can be corrected later; everything else works as before.
- The benchmark also measures the category given to each mistake and uses the same code and instructions as the application.

Out of scope: written mistakes in the daily review, longer texts corrected as a whole, a writing score, DELE exam tasks, dialogues, counting writing in the progress statistics.

## Capabilities

### New Capabilities
- `writing-practice`: the writing task of a lesson, checked corrections, saved sentences and mistakes, and the overview of mistakes.

### Modified Capabilities
- `verb-conjugation`: recognises a written form, and forms that wrongly follow the regular pattern.
- `correction-benchmark`: measures mistake categories, and ties the application to measured instructions.

## Impact

- New module `writing`, with pages, Romanian texts and a database migration with two tables. New lookup in the `conjugation` module.
- `spring-ai-ollama` becomes a dependency of the application instead of the tests only. The Ollama client moves from the test sources to the new module, and the benchmark uses it from there.
- Optional at run time: Ollama with `gemma4:26b` (18.7 GB on disk). No sentence leaves the computer.
