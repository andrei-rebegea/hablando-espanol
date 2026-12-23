# spaced-repetition Specification

## Purpose

Brings back the tenses and persons of past lessons shortly before the learner would forget them, with the verbs they missed first, so that practice goes where it is needed.

## ADDED Requirements

### Requirement: Review schedule from recorded answers
The system SHALL schedule each combination of lesson, tense and person that a profile has answered, with the FSRS memory model, from all recorded answers of that profile. A correct answer SHALL lengthen the time to the next review; a wrong answer or another form SHALL shorten it. The next review SHALL be at least one day after the last answer.

#### Scenario: Missed form
- **WHEN** a learner answers the presente of a lesson for `vosotros` wrongly for the first time
- **THEN** it is due the next day

#### Scenario: Remembered form
- **WHEN** a learner answers correctly on the day a form is due
- **THEN** the next interval is longer than the previous one

#### Scenario: Answers from before the feature
- **WHEN** a profile has recorded answers and opens the lessons page
- **THEN** the exercises due today are based on those answers

#### Scenario: Two profiles
- **WHEN** one of two profiles has exercises due
- **THEN** the other profile's schedule is not affected

### Requirement: Daily review
The system SHALL offer a review of the exercises due today, at most 15 at a time, choosing first the ones most likely to be forgotten. The lessons page SHALL show how many are due, before the next lesson. Reviews SHALL use the drill's checking, feedback and translation.

#### Scenario: Exercises due
- **WHEN** a learner with exercises due opens the lessons page
- **THEN** it shows their number and a link to the review

#### Scenario: Nothing due
- **WHEN** a learner with nothing due opens the review
- **THEN** the page says so and shows the date of the next review

#### Scenario: Reviewed today
- **WHEN** a learner answers an exercise in the review
- **THEN** it is not due again on the same day

### Requirement: Missed verbs first
For each scheduled combination, the system SHALL remember the verbs whose latest answer was wrong or another form. When the combination is due, the review SHALL ask those verbs; when there are none, it SHALL ask the verb that was asked longest ago. The learner SHALL be able to see the list of missed verbs.

#### Scenario: Irregular verb missed
- **WHEN** a learner answered `ser` correctly and `ir` wrongly for the same lesson, tense and person, and it is due
- **THEN** the review asks `ir`

#### Scenario: Verb learned
- **WHEN** the learner then answers `ir` correctly
- **THEN** `ir` is no longer in the list of missed verbs

### Requirement: Reviews follow the Castilian option
When the profile has the Castilian option off, the review SHALL contain no `vosotros` exercises.

#### Scenario: Option switched off
- **WHEN** a learner with `vosotros` exercises due switches the Castilian option off
- **THEN** those exercises are no longer due

### Requirement: Reviews are not lessons
Answers given in a review SHALL be recorded with the lesson they come from. Finishing a review SHALL NOT record a finished lesson.

#### Scenario: Finished review
- **WHEN** a learner finishes a review
- **THEN** its answers are recorded
- **AND** the number of finished lessons does not change
