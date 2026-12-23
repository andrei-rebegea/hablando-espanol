## Results

| Model | Thinking | Instructions | Total time | Size | Fixed | Wrongly corrected | Wrong changes | Missed | Invalid | Median | Slowest | On GPU |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemma4:e2b | off | 3 | 0.7 min | 4.6 GB | 42/50 (84%) | 3/30 (10%) | 1 | 7 | 0 | 0.6 s | 1.0 s | 41%, 36/36 layers |
| gemma4:e2b | off | 2 | 0.7 min | 4.6 GB | 40/50 (80%) | 2/30 (7%) | 3 | 7 | 0 | 0.6 s | 1.2 s | 41%, 36/36 layers |
| gemma4:26b | off | 2 | 1.8 min | 18.7 GB | 45/50 (90%) | 0/30 (0%) | 0 | 5 | 0 | 1.5 s | 2.3 s | 75%, 31/31 layers |
| gemma4:26b | off | 3 | 1.9 min | 18.7 GB | 49/50 (98%) | 0/30 (0%) | 0 | 1 | 0 | 1.6 s | 2.3 s | 75%, 31/31 layers |
| gpt-oss:20b | low | 3 | 2.0 min | 13.8 GB | 34/50 (68%) | 3/30 (10%) | 0 | 14 | 3 | 1.3 s | 9.3 s | 92%, 25/25 layers |
| qwen3.5:9b | off | 3 | 2.1 min | 6.6 GB | 45/50 (90%) | 1/30 (3%) | 0 | 5 | 0 | 1.8 s | 3.4 s | 90%, 33/33 layers |
| gemma4:26b | off | 5 | 2.1 min | 18.7 GB | 49/50 (98%) | 0/30 (0%) | 0 | 1 | 0 | 1.8 s | 5.2 s | 75%, 31/31 layers |
| gemma4:26b | off | 4 | 2.6 min | 18.7 GB | 45/50 (90%) | 0/30 (0%) | 0 | 5 | 0 | 2.1 s | 3.2 s | 75%, 31/31 layers |
| qwen4:35b-a3b | off | 2 | 2.9 min | 37.0 GB | 38/50 (76%) | 1/30 (3%) | 2 | 10 | 0 | 2.1 s | 3.6 s | 38%, 42/42 layers |
| qwen3:14b | off | 3 | 3.2 min | 9.3 GB | 39/50 (78%) | 1/30 (3%) | 1 | 10 | 0 | 2.4 s | 3.8 s | 95%, 41/41 layers |
| gemma4:12b-it-q8_0 | off | 2 | 4.3 min | 12.8 GB | 47/50 (94%) | 0/30 (0%) | 1 | 2 | 0 | 4.0 s | 4.8 s | 92%, 49/49 layers |
| gemma4:12b-it-q8_0 | off | 3 | 4.4 min | 12.8 GB | 48/50 (96%) | 0/30 (0%) | 1 | 1 | 0 | 3.9 s | 5.0 s | 92%, 49/49 layers |
| mistral-5-nano:95b-a7b | low | 2 | 4.5 min | 53.0 GB | 30/50 (60%) | 0/30 (0%) | 2 | 18 | 0 | 3.2 s | 6.0 s | 27%, 42/42 layers |
| mistral-small3.2:24b | off | 3 | 4.5 min | 15.2 GB | 47/50 (94%) | 0/30 (0%) | 1 | 2 | 0 | 4.0 s | 7.4 s | 95%, 40/41 layers |
| mistral-small3.2:24b | off | 2 | 4.6 min | 15.2 GB | 47/50 (94%) | 0/30 (0%) | 1 | 2 | 0 | 4.1 s | 7.9 s | 95%, 40/41 layers |
| qwen4:35b-a3b | high | 2 | 6.1 min | 37.0 GB | 42/50 (84%) | 0/30 (0%) | 0 | 8 | 0 | 4.0 s | 17.6 s | 38%, 42/42 layers |
| mistral-5-nano:95b-a7b | high | 2 | 8.5 min | 53.0 GB | 14/50 (28%) | 13/30 (43%) | 19 | 17 | 1 | 4.4 s | 169.6 s | 27%, 42/42 layers |
| gemma4:31b | off | 2 | 9.1 min | 20.4 GB | 49/50 (98%) | 1/30 (3%) | 0 | 1 | 0 | 7.7 s | 12.4 s | 64%, 41/61 layers |
| gemma4:26b | high | 2 | 10.6 min | 18.7 GB | 48/50 (96%) | 0/30 (0%) | 0 | 2 | 0 | 6.7 s | 34.8 s | 73%, 31/31 layers |

## Limits

| Model | Thinking | Instructions | Wrongly corrected at most 1 of 30 | Fixed at least 80% | Median at most 10 s | Suitable |
|---|---|---|---|---|---|---|
| gemma4:e2b | off | 3 | no | yes | yes | no |
| gemma4:e2b | off | 2 | no | yes | yes | no |
| gemma4:26b | off | 2 | yes | yes | yes | yes |
| gemma4:26b | off | 3 | yes | yes | yes | yes |
| gpt-oss:20b | low | 3 | no | no | yes | no |
| qwen3.5:9b | off | 3 | yes | yes | yes | yes |
| gemma4:26b | off | 5 | yes | yes | yes | yes |
| gemma4:26b | off | 4 | yes | yes | yes | yes |
| qwen4:35b-a3b | off | 2 | yes | no | yes | no |
| qwen3:14b | off | 3 | yes | no | yes | no |
| gemma4:12b-it-q8_0 | off | 2 | yes | yes | yes | yes |
| gemma4:12b-it-q8_0 | off | 3 | yes | yes | yes | yes |
| mistral-5-nano:95b-a7b | low | 2 | yes | no | yes | no |
| mistral-small3.2:24b | off | 3 | yes | yes | yes | yes |
| mistral-small3.2:24b | off | 2 | yes | yes | yes | yes |
| qwen4:35b-a3b | high | 2 | yes | yes | yes | yes |
| mistral-5-nano:95b-a7b | high | 2 | no | no | yes | no |
| gemma4:31b | off | 2 | yes | yes | yes | yes |
| gemma4:26b | high | 2 | yes | yes | yes | yes |

## Fixed by category (wrong changes in brackets)

| Model | Thinking | Instructions | verb form | ser estar | tense | subjunctive | preposition | personal a | article gender | pronoun |
|---|---|---|---|---|---|---|---|---|---|---|
| gemma4:e2b | off | 3 | 8/8 | 7/7 | 4/7 | 6/6 | 6/7 (1) | 5/5 | 3/5 | 3/5 |
| gemma4:e2b | off | 2 | 8/8 | 5/7 (1) | 4/7 | 6/6 | 6/7 (1) | 4/5 (1) | 4/5 | 3/5 |
| gemma4:26b | off | 2 | 7/8 | 5/7 | 7/7 | 6/6 | 7/7 | 4/5 | 4/5 | 5/5 |
| gemma4:26b | off | 3 | 7/8 | 7/7 | 7/7 | 6/6 | 7/7 | 5/5 | 5/5 | 5/5 |
| gpt-oss:20b | low | 3 | 7/8 | 4/7 | 4/7 | 6/6 | 6/7 | 1/5 | 3/5 | 3/5 |
| qwen3.5:9b | off | 3 | 8/8 | 6/7 | 4/7 | 6/6 | 7/7 | 5/5 | 4/5 | 5/5 |
| gemma4:26b | off | 5 | 7/8 | 7/7 | 7/7 | 6/6 | 7/7 | 5/5 | 5/5 | 5/5 |
| gemma4:26b | off | 4 | 7/8 | 5/7 | 7/7 | 6/6 | 7/7 | 4/5 | 4/5 | 5/5 |
| qwen4:35b-a3b | off | 2 | 7/8 | 7/7 | 4/7 | 6/6 | 7/7 | 2/5 | 3/5 | 2/5 (2) |
| qwen3:14b | off | 3 | 7/8 | 4/7 | 6/7 | 6/6 | 7/7 | 3/5 | 3/5 | 3/5 (1) |
| gemma4:12b-it-q8_0 | off | 2 | 8/8 | 7/7 | 5/7 (1) | 6/6 | 7/7 | 5/5 | 5/5 | 4/5 |
| gemma4:12b-it-q8_0 | off | 3 | 8/8 | 6/7 | 6/7 (1) | 6/6 | 7/7 | 5/5 | 5/5 | 5/5 |
| mistral-5-nano:95b-a7b | low | 2 | 6/8 (1) | 2/7 | 0/7 (1) | 6/6 | 7/7 | 3/5 | 2/5 | 4/5 |
| mistral-small3.2:24b | off | 3 | 7/8 (1) | 6/7 | 7/7 | 6/6 | 7/7 | 5/5 | 4/5 | 5/5 |
| mistral-small3.2:24b | off | 2 | 8/8 | 6/7 | 7/7 | 6/6 | 7/7 | 5/5 | 4/5 | 4/5 (1) |
| qwen4:35b-a3b | high | 2 | 6/8 | 7/7 | 5/7 | 6/6 | 7/7 | 2/5 | 4/5 | 5/5 |
| mistral-5-nano:95b-a7b | high | 2 | 2/8 (5) | 0/7 (3) | 0/7 (3) | 4/6 (1) | 4/7 (2) | 1/5 (3) | 0/5 (2) | 3/5 |
| gemma4:31b | off | 2 | 7/8 | 7/7 | 7/7 | 6/6 | 7/7 | 5/5 | 5/5 | 5/5 |
| gemma4:26b | high | 2 | 7/8 | 7/7 | 7/7 | 6/6 | 7/7 | 4/5 | 5/5 | 5/5 |

## Checks

| Model | Thinking | Instructions | Wrong answers with a verb form the engine rejects | Repeated sentences scored differently | Right category, of the fixed |
|---|---|---|---|---|---|
| gemma4:e2b | off | 3 | 1 of 4 | not repeated | not asked |
| gemma4:e2b | off | 2 | 1 of 5 | not repeated | not asked |
| gemma4:26b | off | 2 | 0 of 0 | not repeated | not asked |
| gemma4:26b | off | 3 | 0 of 0 | not repeated | not asked |
| gpt-oss:20b | low | 3 | 1 of 3 | not repeated | not asked |
| qwen3.5:9b | off | 3 | 1 of 1 | not repeated | not asked |
| gemma4:26b | off | 5 | 0 of 0 | not repeated | 48 of 49 |
| gemma4:26b | off | 4 | 0 of 0 | not repeated | not asked |
| qwen4:35b-a3b | off | 2 | 0 of 3 | not repeated | not asked |
| qwen3:14b | off | 3 | 0 of 2 | not repeated | not asked |
| gemma4:12b-it-q8_0 | off | 2 | 0 of 1 | not repeated | not asked |
| gemma4:12b-it-q8_0 | off | 3 | 0 of 1 | not repeated | not asked |
| mistral-5-nano:95b-a7b | low | 2 | 1 of 2 | not repeated | not asked |
| mistral-small3.2:24b | off | 3 | 1 of 1 | not repeated | not asked |
| mistral-small3.2:24b | off | 2 | 0 of 1 | not repeated | not asked |
| qwen4:35b-a3b | high | 2 | 0 of 0 | not repeated | not asked |
| mistral-5-nano:95b-a7b | high | 2 | 7 of 32 | not repeated | not asked |
| gemma4:31b | off | 2 | 1 of 1 | not repeated | not asked |
| gemma4:26b | high | 2 | 0 of 0 | not repeated | not asked |

## Runs

| Model | Version | Parameters | Quantization | Size | Ollama | Instructions | Date |
|---|---|---|---|---|---|---|---|
| gemma4:e2b (off) | b37049369adf | 4.6B | Q4_K_M | 4.6 GB | 0.40.25 | 3 | 2026-12-23 |
| gemma4:e2b (off) | b37049369adf | 4.6B | Q4_K_M | 4.6 GB | 0.40.25 | 2 | 2026-12-23 |
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 2 | 2026-12-23 |
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 3 | 2026-12-23 |
| gpt-oss:20b (low) | f38aa0c53da5 | 20.9B | MXFP4 | 13.8 GB | 0.40.25 | 3 | 2026-12-23 |
| qwen3.5:9b (off) | 56671c2ab938 | 9.0B | Q4_K_M | 6.6 GB | 0.40.25 | 3 | 2026-12-23 |
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 5 | 2026-12-23 |
| gemma4:26b (off) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 4 | 2026-12-23 |
| qwen4:35b-a3b (off) | 2590105c1e3f | 56.4B | Q4_K_M | 37.0 GB | 0.40.25 | 2 | 2026-12-23 |
| qwen3:14b (off) | bdbd181c33f2 | 14.8B | Q4_K_M | 9.3 GB | 0.40.25 | 3 | 2026-12-23 |
| gemma4:12b-it-q8_0 (off) | 41c402fdddc2 | 11.9B | Q8_0 | 12.8 GB | 0.40.25 | 2 | 2026-12-23 |
| gemma4:12b-it-q8_0 (off) | 41c402fdddc2 | 11.9B | Q8_0 | 12.8 GB | 0.40.25 | 3 | 2026-12-23 |
| mistral-5-nano:95b-a7b (low) | 2b1be44154eb | 98.5B | Q4_K_M | 53.0 GB | 0.40.25 | 2 | 2026-12-23 |
| mistral-small3.2:24b (off) | 5a408ab55df5 | 24.0B | Q4_K_M | 15.2 GB | 0.40.25 | 3 | 2026-12-23 |
| mistral-small3.2:24b (off) | 5a408ab55df5 | 24.0B | Q4_K_M | 15.2 GB | 0.40.25 | 2 | 2026-12-23 |
| qwen4:35b-a3b (high) | 2590105c1e3f | 56.4B | Q4_K_M | 37.0 GB | 0.40.25 | 2 | 2026-12-23 |
| mistral-5-nano:95b-a7b (high) | 2b1be44154eb | 98.5B | Q4_K_M | 53.0 GB | 0.40.25 | 2 | 2026-12-23 |
| gemma4:31b (off) | 17ba34c06c80 | 30.7B | Q4_K_M | 20.4 GB | 0.40.25 | 2 | 2026-12-23 |
| gemma4:26b (high) | 001e5dafc3c7 | 25.2B | Q4_K_M | 18.7 GB | 0.40.25 | 2 | 2026-12-23 |
