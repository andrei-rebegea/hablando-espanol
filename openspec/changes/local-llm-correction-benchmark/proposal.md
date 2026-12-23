# Proposal

## Why

The first planned AI feature lets learners write Spanish sentences and get corrections explained in Romanian. A learner at A2 cannot tell a wrong correction from a right one, so before building it we need to know how often local models correct wrongly, and what the best result on the current computer is.

## What Changes

- A test set written for this project: 80 Spanish sentences, 50 with mistakes typical of Romanian speakers and 30 correct.
- A benchmark, run on demand, that asks local Ollama models to correct them and scores the answers without an LLM.
- A comparison of seven models, from one that fits easily in the graphics memory to one that needs most of the RAM.
- A written result with a decision: which model to use, for which kinds of mistakes, or not to build the feature this way.

Out of scope: any learner-facing feature, fine-tuning, cloud models, RAG and speech.

## Capabilities

### New Capabilities
- `correction-benchmark`: the test set, the scoring and the report used to decide whether a language model may correct learners.

### Modified Capabilities
<!-- None. -->

## Impact

- New test code, test data and a results page in `docs/technical-decisions`. The application does not change.
- New test dependency: Spring AI (Ollama client).
- The computer needs a newer Ollama (0.40.25; 0.40.19 is installed) and about 157 GB of model downloads. Models are not part of the repository.
