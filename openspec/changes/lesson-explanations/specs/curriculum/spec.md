# Spec Delta

## ADDED Requirements

### Requirement: Lesson explanation
Every lesson SHALL have an explanation in Romanian with at least one rule, a conjugation table for each tense of the lesson, and at least two Spanish examples with Romanian translations. The table forms SHALL come from the conjugation engine.

#### Scenario: Regular present tense
- **WHEN** the explanation of the first A2 lesson is requested
- **THEN** it states the rules for regular verbs in -ar, -er and -ir
- **AND** its table shows `habláis`, `coméis` and `vivís` for `vosotros`

### Requirement: Explanation shown first
Opening a lesson from the lessons page SHALL show its explanation, with a button that starts the drill.

#### Scenario: Opening a lesson
- **WHEN** the learner opens a lesson from the lessons page
- **THEN** the rules, the table and the examples are shown
- **AND** a button leads to the lesson's drill

### Requirement: Explanations follow the Castilian option
When the profile's Castilian option is off, explanations SHALL leave out `vosotros` notes, table rows and examples.

#### Scenario: Castilian option off
- **WHEN** a learner with the Castilian option off opens the first A2 lesson
- **THEN** the page does not contain `vosotros` or `habláis`

### Requirement: Valid explanation data
At startup, the system SHALL refuse to start if a lesson has no explanation, an explanation refers to an unknown lesson, a table verb is not in the verb catalog, or a verb form marked in an example is not a form of the lesson's verbs and tenses.

#### Scenario: Misspelled form in an example
- **WHEN** an example of a lesson marks a form that the lesson's verbs do not have
- **THEN** the application does not start and the error names the lesson and the form
