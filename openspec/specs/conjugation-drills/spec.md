# conjugation-drills Specification

## Purpose

Gives every lesson fill-in-the-verb exercises built from its grammar target and verbs and checked by the conjugation engine, so that learners can practise daily without an LLM and get precise feedback on their mistakes.

## Requirements

### Requirement: Drill from a lesson
The system SHALL generate a drill for a lesson: a list of items (15 by default), each a different sentence of the lesson with a blank for a verb from the lesson, in a tense and person of its grammar target. Each item SHALL show the infinitive and the tense name, and the subject pronoun unless the sentence names its subject.

#### Scenario: Items follow the lesson
- **WHEN** a drill is generated for the lesson on the pretérito indefinido of `ser`, `ir`, `estar` and `tener`
- **THEN** it has 15 different sentences
- **AND** every item uses one of those verbs, the pretérito indefinido, and one of the lesson's persons

### Requirement: Castilian option respected
When the current profile has the Castilian option off, a drill SHALL contain no `vosotros` items. When the option is on and the lesson's persons include `vosotros`, the drill SHALL contain at least one `vosotros` item.

#### Scenario: Castilian option off
- **WHEN** a drill is generated for a learner with the Castilian option off
- **THEN** no item uses `vosotros`

#### Scenario: Castilian option on
- **WHEN** a drill is generated for a learner with the Castilian option on, for a lesson whose persons include `vosotros`
- **THEN** at least one item uses `vosotros`

### Requirement: Variation between attempts
Repeating a lesson SHALL produce a drill that differs from the previous attempt in its items or their order, while still following the lesson's grammar target and verbs.

#### Scenario: Two attempts
- **WHEN** a learner does the same lesson twice
- **THEN** the second drill is not identical to the first

### Requirement: Answer checking
The system SHALL check each answer against the conjugation engine. It SHALL ignore letter case and extra spaces, accept any valid variant (both the `-ra` and the `-se` imperfect subjunctive), and classify the answer as one of: correct; correct except for accent marks; a real form of the same verb for another tense or person; or wrong. Except for correct answers, the feedback SHALL show the expected form.

#### Scenario: Correct answer
- **WHEN** the item is `ir`, pretérito indefinido, `vosotros` and the answer is ` Fuisteis `
- **THEN** the answer is correct

#### Scenario: Missing accent mark
- **WHEN** the item is `hablar`, presente, `vosotros` and the answer is `hablais`
- **THEN** the answer is classified as correct except for accent marks
- **AND** the feedback shows `habláis`

#### Scenario: Another person of the same verb
- **WHEN** the item is `ir`, pretérito indefinido, `vosotros` and the answer is `fuiste`
- **THEN** the answer is classified as a form of the same verb for another person
- **AND** the feedback says it is the `tú` form and shows `fuisteis`

#### Scenario: Both imperfect subjunctive forms
- **WHEN** the item is `hablar`, pretérito imperfecto de subjuntivo, `yo` and the answer is `hablase`
- **THEN** the answer is correct

#### Scenario: Wrong answer
- **WHEN** the item is `tener`, pretérito indefinido, `yo` and the answer is `tení`
- **THEN** the answer is wrong
- **AND** the feedback shows `tuve`

### Requirement: Pronominal verbs need the pronoun
For a pronominal verb, the expected answer SHALL include the reflexive pronoun (`me levanto`). An answer that is the right verb form without the pronoun SHALL be classified as wrong, with feedback that names the missing pronoun.

#### Scenario: Missing reflexive pronoun
- **WHEN** the item is `levantarse`, presente, `yo` and the answer is `levanto`
- **THEN** the answer is wrong
- **AND** the feedback says the pronoun `me` is missing and shows `me levanto`

### Requirement: Finishing a drill
A drill SHALL be finished when every item has an answer. At the end, the system SHALL show how many answers were correct, correct except for accents, other forms and wrong, and SHALL record the lesson as finished for the current profile.

#### Scenario: Drill summary
- **WHEN** the learner answers the last item of a drill
- **THEN** a summary with the count of each outcome is shown
- **AND** the lesson is recorded as finished for the current profile

### Requirement: Explanation available during the drill
The drill page SHALL give access to the lesson's explanation without leaving the page. The explanation SHALL be collapsed until the learner opens it.

#### Scenario: Looking up the rule
- **WHEN** the learner opens a lesson's drill
- **THEN** the page contains the lesson's explanation, collapsed

### Requirement: Translation after the answer
The system SHALL show the Romanian translation of a sentence after the learner answers it, and SHALL NOT show it before.

#### Scenario: Translation shown after answering
- **WHEN** the learner answers an item
- **THEN** the feedback includes the translation of that sentence
- **AND** the translation of the next item is not shown
