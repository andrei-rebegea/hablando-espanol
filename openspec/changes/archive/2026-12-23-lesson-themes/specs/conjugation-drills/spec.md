# Spec Delta

## MODIFIED Requirements

### Requirement: Drill from a lesson
The system SHALL generate a drill for a lesson: a list of items (15 by default), each a different sentence of the lesson with a blank for a verb from the lesson, in a tense and person of its grammar target. Each item SHALL show the infinitive and the tense name, and the subject pronoun unless the sentence names its subject.

#### Scenario: Items follow the lesson
- **WHEN** a drill is generated for the lesson on the pretérito indefinido of `ser`, `ir`, `estar` and `tener`
- **THEN** it has 15 different sentences
- **AND** every item uses one of those verbs, the pretérito indefinido, and one of the lesson's persons

## ADDED Requirements

### Requirement: Translation after the answer
The system SHALL show the Romanian translation of a sentence after the learner answers it, and SHALL NOT show it before.

#### Scenario: Translation shown after answering
- **WHEN** the learner answers an item
- **THEN** the feedback includes the translation of that sentence
- **AND** the translation of the next item is not shown
