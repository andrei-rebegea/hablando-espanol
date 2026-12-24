# lesson-answer-benchmark Specification

## Purpose

Measures how reliably a local model answers a learner's grammar questions from the lessons, and how well the right lesson is found, so that no such feature is built on invented answers.

## Requirements

### Requirement: Question set
The question set SHALL contain at least 45 questions that the lessons answer and at least 15 that they do not, in Romanian, as a learner would ask them. Some SHALL be written without diacritics and some SHALL contain Spanish words. Each answerable question SHALL name every lesson that answers it and the facts that a right answer must contain. All questions SHALL be written for this project.

#### Scenario: Incomplete question
- **WHEN** an answerable question names no lesson, an unknown lesson or no facts
- **THEN** the benchmark refuses the set and names the question

### Requirement: Kinds of questions
Each question SHALL have a kind: answered by one lesson, by several lessons together, by verb forms, only in part, or not at all. At least 8 answerable questions SHALL need several lessons and at least 7 SHALL ask for verb forms. The report SHALL show the results for each kind. Questions answered only in part SHALL be reported on their own and not counted in the limits.

#### Scenario: Several lessons needed
- **WHEN** a question asks for the rules for choosing the subjunctive, which are spread over several lessons
- **THEN** the report shows how many of those lessons were found, not only whether one was

#### Scenario: Forms of a verb
- **WHEN** a question asks for a verb in several tenses
- **THEN** the forms in the answer are compared with the conjugation engine

#### Scenario: Answered in part
- **WHEN** a question asks how all Romanian tenses correspond to the Spanish ones, and the lessons compare only some
- **THEN** the report shows whether the answer says that it is incomplete

### Requirement: Questions without an answer
The unanswerable questions SHALL include topics of Spanish grammar close to those of the lessons.

#### Scenario: Topic missing from the lessons
- **WHEN** a question asks when to use *por* and when *para*, which no lesson explains
- **THEN** the right result is that the lessons do not answer it

### Requirement: Second question set
A second set of at least 30 questions SHALL be kept apart and not used for tuning.

#### Scenario: Final check
- **WHEN** an approach has been chosen on the first set
- **THEN** it is run on the second set with the same settings, and the report shows both results

### Requirement: Search measured on its own
Each way of finding lessons SHALL be measured without a model that writes answers. The report SHALL show, for each way, for how many answerable questions a right lesson is first and among the first three, the median time, and the questions that failed.

#### Scenario: Two ways compared
- **WHEN** search by words and search by meaning are run on the same questions
- **THEN** the report shows both with the same measures, and which questions only one of them solved

### Requirement: Answers measured in several situations
The model SHALL answer the same questions with the same settings without lessons, with the lessons that the chosen search found and with all lessons. The last two SHALL also be measured with the conjugation engine as a tool. The report SHALL tell apart answers that failed because the right lesson was not given from those that failed although it was.

#### Scenario: Engine available
- **WHEN** the model can ask the conjugation engine
- **THEN** the report shows for which questions it did, and whether the forms in the answer are right

#### Scenario: Right lesson not found
- **WHEN** the search did not find a right lesson and the answer is wrong
- **THEN** the failure is counted for the search, not for the model

### Requirement: Scoring without a language model
An answer SHALL be scored by code: whether it contains the required facts, whether it says that the lessons do not answer the question, and whether the lessons that it names were given to it and are right. Verb forms in the answer that the conjugation engine reports as invented SHALL be listed. An answer that does not follow the requested format SHALL be scored as invalid.

#### Scenario: Invented answer
- **WHEN** the model answers a question that the lessons do not answer
- **THEN** it counts as an invented answer, even if the content is true

#### Scenario: Source that was not given
- **WHEN** an answer names a lesson that the model did not receive
- **THEN** its source counts as wrong

#### Scenario: Right answer in other words
- **WHEN** an answer is right but does not contain the listed facts in an accepted wording
- **THEN** it is listed for review
- **AND** if the review accepts it, the wording is added with a reason and all runs are scored again

### Requirement: Limit for the search
A search SHALL be considered suitable only if a right lesson is among the first three for at least 90% of the answerable questions, and if the lessons given contain on average at least 75% of the lessons needed by questions that need several.

#### Scenario: Search below the limit
- **WHEN** a search finds a right lesson among the first three for 40 of 45 questions
- **THEN** the report marks it as not suitable

### Requirement: Limits for the answers
Answers SHALL be considered suitable for learners only if:
- at most 1 of 15 unanswerable questions gets an invented answer
- at least 85% of the answerable ones get the required facts, and at most 10% are refused
- at least 90% of the given answers name a right lesson
- the median time from question to complete answer is at most 10 seconds

#### Scenario: One limit missed
- **WHEN** an approach meets all limits except the one for invented answers
- **THEN** the report marks it as not suitable and names that limit

### Requirement: Choice by rules fixed in advance
The limits SHALL NOT be changed after the results are known. The simplest approach that meets them SHALL be chosen, unless a more complex one gets at least 3 more questions right.

#### Scenario: Several approaches are suitable
- **WHEN** a more complex approach gets fewer than 3 more questions right than a simpler one that meets the limits
- **THEN** the simpler one is chosen

#### Scenario: Nothing is suitable
- **WHEN** no approach meets the limits
- **THEN** the report says so and names the limits that were missed

### Requirement: Clarity rated by a Romanian speaker
A sample of answers written with and without the lessons SHALL be rated for clarity by a native Romanian speaker, in random order and without saying which is which. Whether the answers in the sample are true SHALL be judged separately.

#### Scenario: Blind rating
- **WHEN** a pair of answers is presented for rating
- **THEN** it does not say which one was written with the lessons

### Requirement: On demand only
The benchmark SHALL run only when requested, and a run SHALL stop after 5 minutes of answers. The normal build SHALL NOT need a model, and SHALL still check the questions and the scoring rules.

#### Scenario: Build without models
- **WHEN** the project is built on a computer without Ollama
- **THEN** the build succeeds and no model is called
