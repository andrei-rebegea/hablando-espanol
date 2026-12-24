## Results

| Model | Thinking | Instructions | Total time | Size | Fixed | Wrongly corrected | Wrong changes | Missed | Invalid | Median | Slowest | On GPU |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemma4:26b | off | 5 | 0.9 min | 18.7 GB | 23/25 (92%) | 0/15 (0%) | 0 | 2 | 0 | 1.5 s | 2.1 s | 71%, 31/31 layers |

## Limits

| Model | Thinking | Instructions | Wrongly corrected at most 1 of 30 | Fixed at least 80% | Median at most 10 s | Suitable |
|---|---|---|---|---|---|---|
| gemma4:26b | off | 5 | yes | yes | yes | yes |

## Fixed by category (wrong changes in brackets)

| Model | Thinking | Instructions | verb form | ser estar | tense | subjunctive | preposition | personal a | article gender | pronoun |
|---|---|---|---|---|---|---|---|---|---|---|
| gemma4:26b | off | 5 | 4/4 | 2/3 | 2/3 | 3/3 | 3/3 | 3/3 | 3/3 | 3/3 |

## Checks

| Model | Thinking | Instructions | Wrong answers with a verb form the engine rejects | Repeated sentences scored differently | Right category, of the fixed |
|---|---|---|---|---|---|
| gemma4:26b | off | 5 | 0 of 0 | not repeated | 23 of 23 |

## Runs

| Model | Version | Parameters | Quantization | Size | Ollama | Instructions | Date |
|---|---|---|---|---|---|---|---|
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 5 | 2026-12-24 |
