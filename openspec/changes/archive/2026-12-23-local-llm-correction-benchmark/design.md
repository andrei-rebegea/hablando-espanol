# Design

## Context

- Computer: RTX 5060 Ti with 16 GB of graphics memory (about 15.9 GB free), 93 GB of RAM (about 86 GB available), i9-14900K, 722 GB of free disk. Ollama 0.40.19 runs as a system service.
- The project already has a conjugation engine that can check verb forms and is itself tested against a reference.
- See `proposal.md` for the motivation.

## Goals / Non-Goals

**Goals:** a decision that can be defended with numbers; the best result this computer can give; code that the later feature can reuse.

**Non-Goals:** a general ranking of models. 80 sentences are enough to reject a bad model, not to separate two good ones.

## Decisions

### Seven models in three groups

Download sizes come from the Ollama registry (December 23, 2026).

| Group | Model | Size | Why |
|---|---|---|---|
| Fits in graphics memory | `gemma4:e2b` | 4.6 GB | already installed; the baseline |
| | `gemma4:12b-it-q8_0` | 12.8 GB | the largest Gemma that fits, at high precision |
| | `mistral-small3.2:24b` | 15.2 GB | the largest dense model at the limit; European vendor |
| Slightly larger | `gemma4:26b` | 18.7 GB | mixture of experts, 4B active, so it should stay fast |
| | `gemma4:31b` | 20.4 GB | the strongest dense Gemma; expected to be slow |
| Best case, mostly in RAM | `qwen4:35b-a3b` | 37.0 GB | newest Qwen, about 3B active |
| | `mistral-5-nano:95b-a7b` | 53.0 GB | released December 17, 2026; 95B parameters, 6.7B active, about 50 languages |

A mixture-of-experts model uses only a few of its parameters per token, so it can stay usable with most of its weights in RAM. A dense model reads all of them for every token and slows down quickly. The third group tests the first idea; `gemma4:31b` tests the second.

Not included: `mistral-5-flash` (232 GB, larger than the RAM), models offered only in the cloud, `gpt-oss:20b` and the models made mainly for coding. Any of these can be added with one line if the results leave a question open.

### 30 correct sentences, not 10

With 10 sentences, one mistake is already 10%. Wrong corrections matter most, so that group is larger. Counts are always shown next to percentages.

### One request per sentence, structured answer

The model returns JSON with the corrected sentence, the changes, and an explanation in Romanian. For a changed verb it also names the infinitive, tense and person, which the conjugation engine then checks. The instructions ask for the smallest correction and for unchanged text when nothing is wrong.

Settings: temperature 0, fixed seed, 4,096 tokens of context to save graphics memory. Thinking is off, or at the lowest level where it cannot be turned off (Mistral 5 Nano). High thinking gets 8,192 tokens of context.

The order of the JSON fields is part of the conditions: corrected sentence, changes, explanation. The first full run did not fix it, so the order differed between models; that run was discarded and all models were run again.

Mistral 5 Nano and Qwen4 are designed to think before answering, so they also run with high thinking, whatever their first result. Mistral Small 3.2 has no thinking mode.

With a forced JSON format, Mistral 5 Nano did not think in a short check, even at the high level; without it, it thought and answered normally. Its run with high thinking contains damaged text and does not show what the model can do.

### Fast models first

After the first comparison the user decided to drop every run that takes more than 5 minutes for the 80 sentences, and not to repeat runs for stability. Bigger models return only if no fast one is good enough. A run now stops by itself after 5 minutes. Qwen4 and Mistral 5 Nano without high thinking stay under 5 minutes but missed the limits, so they are not tuned further.

Added candidates: `qwen3.5:9b`, `qwen3:14b` and `gpt-oss:20b` (lowest thinking level, since it cannot be turned off). `gemma4:26b-a4b` has the same digest as `gemma4:26b`, so it is the same model. `gpt-oss:20b` did not always follow the forced format, which may cost it a few points.

### Instructions tuned on one set, checked on another

Version 3 of the instructions adds a list of points to check before calling a sentence correct. Version 4 also asks for the check in writing; it was slower and no better on `gemma4:26b`, so it was dropped. Tuning on the 80 sentences can make results look better than they are, so 40 other sentences (`corrections-new.yaml`: 25 with a mistake, 15 correct) were written before tuning and are used only to check the finalists. The three added models ran only with version 3.

### Scoring by comparison, not by an LLM judge

An LLM judge could share the blind spots of the models it judges. Comparing with accepted corrections is repeatable. Its weakness, valid corrections that nobody listed, is handled by a review that is recorded in the test set.

### Java and Spring AI, in the test sources

The later feature will use the same client and instructions, and the conjugation engine is available directly. The benchmark lives in the test sources, so the application gets no new dependency yet. If Spring AI 2.1.1 does not work with Spring Boot 4.2, the benchmark calls Ollama's HTTP API directly.

Alternative considered: a Python script. Quicker to start, but it could not use the engine and nothing would be reused.

### Results are kept in git

Answers and measurements are stored as a data file, so scoring can be repeated without running the models. The report is a page in `docs/technical-decisions`.

## Risks / Trade-offs

- [Mistral 5 is a week old and marked as a preview; support in Ollama on Linux with part of the model in RAM is unconfirmed] → Try it with one sentence before the full run. If it fails, report that and continue with the other six.
- [Updating Ollama needs administrator rights] → The user runs the command; `gemma4:e2b` can be used before the update.
- [The same assistant writes the test set, the accepted corrections and the review] → Decisions are recorded with reasons, and verb forms are checked by the engine. A native Spanish speaker should review the set before results are presented as more than an internal decision.
- [The learner cannot judge Spanish, only the Romanian explanations] → Clarity and truth are rated separately.
- [Long runs keep the graphics card and RAM busy] → Models run one at a time, results are saved after every sentence, and an interrupted run continues.
- [Model licences differ; Mistral 5 uses a modified MIT licence with extra conditions] → The report names each licence. Models are never committed.
