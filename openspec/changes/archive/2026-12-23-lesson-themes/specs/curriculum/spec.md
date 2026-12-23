# Spec Delta

## ADDED Requirements

### Requirement: Lesson theme and sentences
Every lesson SHALL have a theme with a Romanian name and a set of Spanish sentences with a blank for the verb, most of them about the theme. Each sentence SHALL have a person, a verb and a tense of the lesson, and a Romanian translation. Every lesson SHALL have enough sentences to fill a drill without repetition, with or without `vosotros`.

#### Scenario: Theme shown
- **WHEN** the learner opens the first A2 lesson
- **THEN** the page shows its theme, the kitchen

### Requirement: Valid sentence data
At startup, the system SHALL refuse to start if a lesson has no sentences or too few, or if a sentence uses a verb, tense or person that is not in its lesson or does not have exactly one blank.

#### Scenario: Verb from another lesson
- **WHEN** a sentence uses a verb that its lesson does not list
- **THEN** the application does not start and the error names the lesson and the verb
