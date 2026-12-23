# writing-practice Specification

## Purpose

Lets a learner write their own sentences on the theme of a lesson and get corrections that say how far they can be trusted, and keeps the mistakes for later practice.

## Requirements

### Requirement: Writing task of a lesson
Every lesson SHALL offer an optional writing task that asks for three sentences on the lesson's theme and names verbs and tenses of the lesson. The finished drill and the lesson page SHALL link to it. Skipping it SHALL NOT affect whether the lesson is finished.

#### Scenario: After the drill
- **WHEN** a learner finishes the drill of a lesson
- **THEN** the summary offers the writing task of that lesson

#### Scenario: Task skipped
- **WHEN** a learner finishes the drill and does not write
- **THEN** the lesson counts as finished

### Requirement: One sentence at a time
The learner SHALL submit one sentence at a time and see its correction before the next one. A sentence SHALL have at most 200 characters. An empty or longer text SHALL be refused with a message, and the text SHALL stay in the field.

#### Scenario: Sentence too long
- **WHEN** a learner submits 250 characters
- **THEN** nothing is sent to the model, a message names the limit and the text is kept

### Requirement: Correction with an explanation
For a sentence with mistakes the application SHALL show the corrected sentence with the changed parts marked, and an explanation in Romanian. For a sentence without changes it SHALL say that no mistake was found. The page SHALL state that corrections are made by an AI model and can be wrong. The changed parts SHALL be found by comparing the two sentences, not taken from the model.

#### Scenario: Mistake corrected
- **WHEN** a learner writes "Mi casa es en el centro." and the model corrects it to "Mi casa está en el centro."
- **THEN** "es" and "está" are marked, and the explanation is in Romanian

#### Scenario: Nothing to correct
- **WHEN** the corrected sentence is the same as the original
- **THEN** the page says that no mistake was found, not that the sentence is certainly correct

### Requirement: Verbs checked by the conjugation engine
Every verb form changed by the model SHALL be checked with the conjugation engine. When the engine recognises the new form, the page SHALL show its infinitive, tense and person as given by the engine. When the engine knows the verb but the new form does not belong to it, the correction SHALL be marked as uncertain. Changes that the engine cannot check SHALL NOT be shown as verified.

#### Scenario: Form confirmed
- **WHEN** the model changes "dicieron" to "dijeron"
- **THEN** the page shows "decir, pretérito indefinido, ellos" from the engine

#### Scenario: Model proposes a form that does not exist
- **WHEN** the model changes a form of "dormir" to a form that is not in its paradigm
- **THEN** the correction is marked as uncertain and the engine's nearest form is shown when there is one

#### Scenario: Preposition changed
- **WHEN** the model changes only a preposition
- **THEN** the change is shown without a verified mark

### Requirement: Invented verb forms caught without the model
The application SHALL look for verb forms that do not exist but follow the regular pattern of a known irregular verb, in the corrected sentence. When it finds one, it SHALL show the right form as a hint, separate from the model's correction.

#### Scenario: Mistake missed by the model
- **WHEN** the model leaves "Los niños dormieron toda la noche." unchanged
- **THEN** a hint says that the form should be "durmieron"

### Requirement: Sentences saved
Each submitted sentence SHALL be saved for the current profile with its lesson, time, correction, explanation, and the model and instructions used. Deleting a profile SHALL delete its sentences and their mistakes.

#### Scenario: Profile deleted
- **WHEN** a profile is deleted
- **THEN** its sentences and mistakes are deleted too

### Requirement: Mistakes saved by category
Each corrected mistake SHALL be saved with the original and corrected parts, a category, the result of the engine's check and, for verbs, the infinitive, tense and person. The categories SHALL be verb form, `ser` or `estar`, tense, subjunctive, preposition, personal `a`, article or gender, pronoun, spelling, and other.

#### Scenario: Two mistakes in one sentence
- **WHEN** a learner's sentence has a wrong tense and a missing personal `a`
- **THEN** two mistakes are saved with that sentence, one per category

### Requirement: Overview of mistakes
A page SHALL show the current learner's mistakes: how many per category, most frequent first, and the sentences with their corrections, newest first. Choosing a category SHALL show only its sentences. Uncertain and reported corrections SHALL be left out of the counts and marked in the list.

#### Scenario: Most frequent category
- **WHEN** a learner has five preposition mistakes and two pronoun mistakes
- **THEN** prepositions are listed first, with 5

#### Scenario: Another learner
- **WHEN** a different profile opens the page
- **THEN** it shows only that profile's sentences

### Requirement: Reporting a correction
The learner SHALL be able to report a correction that seems wrong, and to withdraw the report. The report SHALL be saved with the sentence.

#### Scenario: Correction reported
- **WHEN** a learner reports a correction
- **THEN** it is marked as reported, and its mistakes leave the counts

### Requirement: Works without the model
When the model is not available, is too slow or gives an unusable answer, the sentence SHALL be saved without a correction, the learner SHALL be told why in plain Romanian, and SHALL be able to ask for the correction later. All other parts of the application SHALL work as usual.

#### Scenario: Ollama stopped
- **WHEN** a learner submits a sentence while Ollama is stopped
- **THEN** the sentence is saved, the page says that correction is not available now, and a retry is offered

#### Scenario: Lessons without Ollama
- **WHEN** Ollama is not installed
- **THEN** the application starts, and lessons, drills and reviews work

### Requirement: Sentences stay on the computer
Sentences SHALL be sent only to the configured model server, which by default is on the same computer.

#### Scenario: Default configuration
- **WHEN** the application runs with its default settings
- **THEN** sentences are sent only to the local address
