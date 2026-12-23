# Spec Delta

## Purpose

Provides the fixed skeleton of 30-minute lessons that takes a learner from A2 to B1, with each lesson's grammar target, verbs, skill and DELE tags, so that progress can be measured and exercises can be generated around a known plan.

## ADDED Requirements

### Requirement: Ordered lessons from A2 to B1
The system SHALL provide an ordered sequence of lessons covering levels A2 and B1. Each lesson SHALL have a unique identifier, a position in the sequence, the level it belongs to, a Romanian title and a planned duration of 30 minutes.

#### Scenario: Lesson sequence
- **WHEN** the lessons are listed
- **THEN** they are in sequence order, all A2 lessons come before all B1 lessons, and every lesson lasts 30 minutes

### Requirement: Lesson content tags
Each lesson SHALL define its grammar target as one or more tenses with the persons practised, the verbs it uses, the skill it practises, and optionally the DELE tasks it resembles.

#### Scenario: A lesson's tags
- **WHEN** a lesson on the irregular pretérito indefinido is requested
- **THEN** its grammar target includes the pretérito indefinido
- **AND** it lists the verbs it uses, its skill, and any DELE task identifiers it resembles

### Requirement: Grammar coverage from A2 to B1
The A2 to B1 lessons SHALL together practise at least: the present indicative (regular, stem-changing, irregular `yo` forms), pronominal verbs, the pretérito perfecto compuesto, the regular and irregular pretérito indefinido, the pretérito imperfecto and its contrast with the indefinido, the futuro simple, the condicional simple, the pretérito pluscuamperfecto, the affirmative and negative imperative, and the present subjunctive.

#### Scenario: Coverage check
- **WHEN** the grammar targets of all A2 and B1 lessons are combined
- **THEN** every tense in the list above appears in at least one lesson

### Requirement: Vosotros in the plan
Every lesson whose grammar target includes the plural persons SHALL include `vosotros` among its persons, so that Castilian learners practise it in every tense.

#### Scenario: Plural persons include vosotros
- **WHEN** a lesson's grammar target includes `nosotros` or `ellos`
- **THEN** it also includes `vosotros`

### Requirement: Valid curriculum data
At startup, the system SHALL check the curriculum and SHALL refuse to start if a lesson identifier is duplicated, a tense or person is unknown, a verb is not in the conjugation engine's verb catalog, or a DELE task identifier does not exist.

#### Scenario: Unknown verb
- **WHEN** a lesson lists a verb that is not in the verb catalog
- **THEN** the application does not start and the error names the lesson and the verb

#### Scenario: Unknown DELE task
- **WHEN** a lesson refers to the DELE task `B2.P9.T1`
- **THEN** the application does not start and the error names the lesson and the task

### Requirement: Starting point from the learner's level
The system SHALL suggest the first lesson of the learner's current level as the starting point. For a learner at A1, it SHALL suggest the first A2 lesson and say that A1 lessons are not available yet. For a learner at B2, it SHALL say that lessons for that level are not available yet.

#### Scenario: A2 learner
- **WHEN** a learner with current level A2 and no progress opens the lessons page
- **THEN** the first A2 lesson is suggested

#### Scenario: B1 learner
- **WHEN** a learner with current level B1 and no progress opens the lessons page
- **THEN** the first B1 lesson is suggested

#### Scenario: Level without content
- **WHEN** a learner with current level B2 opens the lessons page
- **THEN** the page says that lessons for B2 are not available yet

### Requirement: Next lesson and past lessons
The system SHALL suggest as next lesson the first lesson, from the starting point onwards, that the learner has not finished. The learner SHALL also be able to open any lesson, including finished ones, to practise it again.

#### Scenario: Next lesson after two finished
- **WHEN** an A2 learner has finished the first two A2 lessons
- **THEN** the third A2 lesson is suggested

#### Scenario: Repeating a past lesson
- **WHEN** the learner opens the first A2 lesson after finishing it
- **THEN** the lesson opens and can be practised again

### Requirement: Level completed
When a learner has finished every lesson of their current level, the system SHALL suggest raising the self-assessed level in the profile. It SHALL NOT change the level by itself.

#### Scenario: All A2 lessons finished
- **WHEN** an A2 learner finishes the last A2 lesson
- **THEN** the profile page suggests changing the current level to B1
- **AND** the current level stays A2 until the learner changes it
