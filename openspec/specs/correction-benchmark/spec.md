# correction-benchmark Specification

## Purpose

Measures how reliably a local language model corrects Spanish sentences written by Romanian speakers, so that no correction feature is built on a model that teaches mistakes.

## Requirements

### Requirement: Test set
The test set SHALL contain at least 50 sentences with exactly one mistake and at least 30 correct sentences, in Castilian Spanish at A2 to B1 level. Each sentence with a mistake SHALL have a category and every accepted correction. The categories SHALL cover verb forms, `ser` and `estar`, tense choice, subjunctive, prepositions, the personal `a`, articles and gender, and pronouns. All sentences SHALL be written for this project.

#### Scenario: Incomplete entry
- **WHEN** a sentence with a mistake has no accepted correction, or its original text is listed as one
- **THEN** the benchmark refuses the test set and names the entry

### Requirement: Same conditions for every model
Every model SHALL get the same instructions and the same sentences, one at a time, with fixed sampling settings. When the instructions change, the report SHALL show the version used by each run, and an improvement SHALL be checked on sentences that were not used for tuning. The report SHALL record the exact model version, its settings and the Ollama version. A model SHALL NOT be told whether a sentence contains a mistake.

#### Scenario: Two models
- **WHEN** two models are run
- **THEN** the report shows the same instructions and settings for both, and the version of each

### Requirement: Scoring without a language model
Each answer SHALL be scored by comparing the corrected sentence with the accepted corrections, ignoring letter case, extra spaces and final punctuation. A sentence with a mistake SHALL be scored as fixed, missed (unchanged) or wrongly changed. A correct sentence SHALL be scored as kept or wrongly corrected. An answer that does not follow the requested format SHALL be scored as invalid.

#### Scenario: Correct sentence changed
- **WHEN** a model changes a sentence that has no mistake
- **THEN** it counts as wrongly corrected, even if the new sentence is also good Spanish

#### Scenario: Unlisted correction
- **WHEN** a model fixes a mistake in a way that is not listed
- **THEN** it counts as wrongly changed and is listed for review
- **AND** if the review accepts it, it is added to the test set with a reason and all models are scored again

### Requirement: Measures per model
For each model the report SHALL show, as counts and percentages: mistakes fixed, in total and per category; correct sentences wrongly corrected; wrong changes; invalid answers; the median and slowest response time; and how much of the model ran on the graphics card. It SHALL also show how many wrongly changed verb forms the conjugation engine would have rejected.

#### Scenario: Model larger than the graphics memory
- **WHEN** a model runs partly on the processor
- **THEN** the report shows the share on the graphics card next to its response times

### Requirement: Limits decided in advance
A model SHALL be considered suitable for a learner-facing feature only if it wrongly corrects at most 1 of 30 correct sentences, fixes at least 80% of the mistakes, and has a median response time of at most 10 seconds. The report SHALL state for each model which limits it meets. The limits SHALL NOT be changed after the results are known.

#### Scenario: No model is suitable
- **WHEN** no model meets the three limits
- **THEN** the report says so and names the categories, if any, in which a model made no wrong change

### Requirement: Explanations rated by a Romanian speaker
Explanations in Romanian from the two best models SHALL be rated for clarity by a native Romanian speaker, without showing which model wrote them. Whether each explanation is true SHALL be judged separately.

#### Scenario: Blind rating
- **WHEN** the explanations are presented for rating
- **THEN** they are in random order and the model is not named

### Requirement: On demand only
The benchmark SHALL run only when explicitly requested. The normal build SHALL NOT need Ollama or any model, and SHALL still check the test set and the scoring rules.

#### Scenario: Build without Ollama
- **WHEN** the project is built on a computer without Ollama
- **THEN** the build succeeds and no model is called

### Requirement: Categories measured
When a model gives a category for each mistake, the report SHALL show, for the sentences it fixed, how many mistakes got the category of the test set.

#### Scenario: Wrong category
- **WHEN** a model fixes a missing personal `a` and calls it an article mistake
- **THEN** the sentence counts as fixed and its category as wrong

### Requirement: The application uses measured instructions
The application SHALL use a model, instructions and answer format for which complete results on both sets of sentences are stored, and which meet the limits. The build SHALL fail when this is not the case, without calling a model.

#### Scenario: Instructions changed without measuring
- **WHEN** the instructions used by the application have no stored results
- **THEN** the build fails and names the missing results
