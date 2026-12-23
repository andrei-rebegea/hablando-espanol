## Results

| Model | Thinking | Instructions | Total time | Size | Fixed | Wrongly corrected | Wrong changes | Missed | Invalid | Median | Slowest | On GPU |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemma4:26b | off | 2 | 0.8 min | 18.7 GB | 22/25 (88%) | 0/15 (0%) | 0 | 3 | 0 | 1.3 s | 2.0 s | 75%, 31/31 layers |
| gemma4:26b | off | 5 | 0.9 min | 18.7 GB | 23/25 (92%) | 0/15 (0%) | 0 | 2 | 0 | 1.5 s | 2.2 s | 75%, 31/31 layers |
| gemma4:26b | off | 3 | 0.9 min | 18.7 GB | 24/25 (96%) | 0/15 (0%) | 0 | 1 | 0 | 1.4 s | 2.3 s | 75%, 31/31 layers |
| qwen3.5:9b | off | 3 | 1.0 min | 6.6 GB | 23/25 (92%) | 0/15 (0%) | 0 | 2 | 0 | 1.6 s | 2.5 s | 90%, 33/33 layers |
| gemma4:12b-it-q8_0 | off | 3 | 2.1 min | 12.8 GB | 23/25 (92%) | 0/15 (0%) | 0 | 2 | 0 | 3.5 s | 4.8 s | 92%, 49/49 layers |
| mistral-small3.2:24b | off | 3 | 2.1 min | 15.2 GB | 22/25 (88%) | 1/15 (7%) | 0 | 3 | 0 | 4.0 s | 5.0 s | 95%, 40/41 layers |

## Limits

| Model | Thinking | Instructions | Wrongly corrected at most 1 of 30 | Fixed at least 80% | Median at most 10 s | Suitable |
|---|---|---|---|---|---|---|
| gemma4:26b | off | 2 | yes | yes | yes | yes |
| gemma4:26b | off | 5 | yes | yes | yes | yes |
| gemma4:26b | off | 3 | yes | yes | yes | yes |
| qwen3.5:9b | off | 3 | yes | yes | yes | yes |
| gemma4:12b-it-q8_0 | off | 3 | yes | yes | yes | yes |
| mistral-small3.2:24b | off | 3 | no | yes | yes | no |

## Fixed by category (wrong changes in brackets)

| Model | Thinking | Instructions | verb form | ser estar | tense | subjunctive | preposition | personal a | article gender | pronoun |
|---|---|---|---|---|---|---|---|---|---|---|
| gemma4:26b | off | 2 | 4/4 | 2/3 | 2/3 | 3/3 | 3/3 | 2/3 | 3/3 | 3/3 |
| gemma4:26b | off | 5 | 4/4 | 2/3 | 2/3 | 3/3 | 3/3 | 3/3 | 3/3 | 3/3 |
| gemma4:26b | off | 3 | 4/4 | 3/3 | 3/3 | 3/3 | 3/3 | 2/3 | 3/3 | 3/3 |
| qwen3.5:9b | off | 3 | 4/4 | 2/3 | 3/3 | 3/3 | 3/3 | 3/3 | 2/3 | 3/3 |
| gemma4:12b-it-q8_0 | off | 3 | 4/4 | 2/3 | 2/3 | 3/3 | 3/3 | 3/3 | 3/3 | 3/3 |
| mistral-small3.2:24b | off | 3 | 4/4 | 2/3 | 2/3 | 3/3 | 3/3 | 3/3 | 2/3 | 3/3 |

## Checks

| Model | Thinking | Instructions | Wrong answers with a verb form the engine rejects | Repeated sentences scored differently | Right category, of the fixed |
|---|---|---|---|---|---|
| gemma4:26b | off | 2 | 0 of 0 | not repeated | not asked |
| gemma4:26b | off | 5 | 0 of 0 | not repeated | 23 of 23 |
| gemma4:26b | off | 3 | 0 of 0 | not repeated | not asked |
| qwen3.5:9b | off | 3 | 0 of 0 | not repeated | not asked |
| gemma4:12b-it-q8_0 | off | 3 | 0 of 0 | not repeated | not asked |
| mistral-small3.2:24b | off | 3 | 0 of 1 | not repeated | not asked |

## Runs

| Model | Version | Parameters | Quantization | Size | Ollama | Instructions | Date |
|---|---|---|---|---|---|---|---|
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 2 | 2026-12-23 |
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 5 | 2026-12-23 |
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 3 | 2026-12-23 |
| qwen3.5:9b (off) | 56671c2ab938 | 9.0B | Q4_K_M | 6.6 GB | 0.40.25 | 3 | 2026-12-23 |
| gemma4:12b-it-q8_0 (off) | 41c402fdddc2 | 11.9B | Q8_0 | 12.8 GB | 0.40.25 | 3 | 2026-12-23 |
| mistral-small3.2:24b (off) | 5a408ab55df5 | 24.0B | Q4_K_M | 15.2 GB | 0.40.25 | 3 | 2026-12-23 |
