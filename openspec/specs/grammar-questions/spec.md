# grammar-questions Specification

## Purpose

Lets a learner ask a grammar question in Romanian and get a short answer taken from the lessons, with links to them and verb forms that the learner can check, or an honest "not in the lessons".

## Requirements

### Requirement: One question at a time
A page in the menu, also linked from every lesson, SHALL accept one grammar question of at most 300 characters. Each question SHALL be answered on its own, without earlier ones. An empty or longer text SHALL be refused with a message, and the text SHALL stay in the field.

#### Scenario: Question too long
- **WHEN** a learner submits 400 characters
- **THEN** nothing is sent to the model, a message names the limit and the text is kept

### Requirement: Answer from the lessons
The answer SHALL be in Romanian and based on the lessons and the conjugation engine. It SHALL be shown as answered, as answered in part, or as not in the lessons. The page SHALL state that an AI model writes the answers and that they can be wrong.

#### Scenario: Answer found
- **WHEN** a learner asks why "podemos" does not change its vowel
- **THEN** the page shows an answer in Romanian and the notice about mistakes

#### Scenario: Not in the lessons
- **WHEN** the model reports that the lessons do not answer the question
- **THEN** the page says "nu apare în lecții" and shows no lesson as a source

### Requirement: Sources
The page SHALL link to each existing lesson that the answer names, and SHALL drop names of lessons that do not exist. When the forms came from the engine, the page SHALL say so. An answer with neither SHALL be marked as having no source.

#### Scenario: Lesson that does not exist
- **WHEN** an answer names "a2-04" and "a2-99"
- **THEN** only "a2-04" is linked

#### Scenario: Forms from the engine only
- **WHEN** the model used the engine and names no lesson
- **THEN** the conjugation engine is shown as the source

#### Scenario: No source
- **WHEN** an answer names no existing lesson and the engine was not used
- **THEN** the answer is marked as having no source

### Requirement: Verb forms that can be checked
The page SHALL list the Spanish verb forms of the answer that the engine recognises, with every infinitive, tense and person they can stand for. When the answer contains a regular form of an irregular verb that does not exist, the page SHALL warn and show the right form. When the model asked the engine for a verb, the page SHALL show the table from the engine. It SHALL NOT claim that a recognised form is the right one for the question.

#### Scenario: Form for another person
- **WHEN** an answer translates "ajunsesem" with "habíamos llegado"
- **THEN** the list shows that this form is "llegar, pluscuamperfecto, nosotros"

#### Scenario: Form that does not exist
- **WHEN** an answer contains "dormieron"
- **THEN** a warning shows "durmieron"

#### Scenario: All forms of a verb
- **WHEN** a learner asks how "tener" is conjugated and the model calls the engine
- **THEN** the page shows the forms from the engine for every tense asked for

### Requirement: Questions saved
Each question SHALL be saved for the current profile with its time, answer, sources, the model and the instructions. The page SHALL list the learner's own questions, newest first, and SHALL allow showing only those that the lessons do not answer. The learner SHALL be able to delete a question. Deleting a profile SHALL delete its questions.

#### Scenario: Another learner
- **WHEN** a different profile opens the page
- **THEN** it shows none of the first learner's questions

#### Scenario: Missing topics
- **WHEN** a learner chooses the questions that are not in the lessons
- **THEN** only those are listed

### Requirement: Reporting an answer
The learner SHALL be able to report an answer that seems wrong, and to withdraw the report. The report SHALL be saved with the question.

#### Scenario: Answer reported
- **WHEN** a learner reports an answer
- **THEN** it stays in the list, marked as reported

### Requirement: Works without the model
When the model is not available, is too slow or gives an unusable answer, the question SHALL be saved, the learner SHALL be told in plain Romanian, and SHALL be able to ask again later. All other parts of the application SHALL work as usual.

#### Scenario: Ollama stopped
- **WHEN** a learner asks while Ollama is stopped
- **THEN** the question is saved, the page says that answers are not available now, and a retry is offered

### Requirement: Questions stay on the computer
Questions SHALL be sent only to the configured model server, which by default is on the same computer.

#### Scenario: Default configuration
- **WHEN** the application runs with its default settings
- **THEN** questions are sent only to the local address

### Requirement: Measured before use
The build SHALL fail when the application is set to a model or instructions for answers that have no stored results that meet the limits of the lesson answer benchmark.

#### Scenario: Model changed without measuring
- **WHEN** the configured model for answers has no stored results
- **THEN** the build fails and names the missing measurement
