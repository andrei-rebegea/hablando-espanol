# learning-progress Specification

## Purpose

Records what each learner practises and turns it into feedback on their learning habit: how many lessons they do per day, how consistently they study, and whether their pace is enough to reach their target level by their target date.

## Requirements

### Requirement: Recording finished lessons
The system SHALL record every finished lesson for the current profile with the lesson identifier and the time it was finished. Finishing the same lesson again SHALL be recorded as another session.

#### Scenario: Lesson finished twice
- **WHEN** a learner finishes the same lesson on Monday and again on Tuesday
- **THEN** two finished sessions are recorded for that lesson

### Requirement: Recording answers
The system SHALL record every drill answer for the current profile with the lesson, verb, tense, person, the answer given, its classification and the time it was given.

#### Scenario: Answer recorded
- **WHEN** a learner answers `fuiste` for `ir`, pretérito indefinido, `vosotros`
- **THEN** an answer is recorded with those values and the classification "another person of the same verb"

### Requirement: Lessons per day
The profile page SHALL show the number of lessons finished today and the average number of lessons per day over the last 14 days. There SHALL be no daily minimum or maximum.

#### Scenario: Average over 14 days
- **WHEN** a learner finished 21 lessons in the last 14 days, 2 of them today
- **THEN** the profile page shows 2 lessons today and an average of 1.5 lessons per day

### Requirement: Consistency
The profile page SHALL show on how many of the last 28 days the learner finished at least one lesson.

#### Scenario: Active days
- **WHEN** a learner finished lessons on 20 different days within the last 28 days
- **THEN** the profile page shows 20 active days out of 28

### Requirement: Estimated study time per level step
The system SHALL use a configurable estimate of study hours for each level step (A1 to A2, A2 to B1, B1 to B2, B2 to C1). Each finished lesson SHALL count as 30 minutes of study. The estimates SHALL be shown to the learner as estimates.

#### Scenario: Hours needed from A2 to B2
- **WHEN** the estimates are 200 hours for A2 to B1 and 200 hours for B1 to B2
- **THEN** a learner at A2 with target B2 needs an estimated 400 hours, which is 800 lessons

### Requirement: On-track status
The system SHALL compare the learner's recent pace (average lessons per day over the last 14 days) with the pace needed to reach the target level by the target date (remaining estimated lessons divided by the days left), and SHALL show whether the learner is on track, together with both numbers.

#### Scenario: On track
- **WHEN** a learner needs 700 more lessons, has 350 days left and averaged 2.1 lessons per day over the last 14 days
- **THEN** the profile page shows "on track", a needed pace of 2.0 lessons per day and a recent pace of 2.1

#### Scenario: Behind
- **WHEN** a learner needs 700 more lessons, has 350 days left and averaged 1.2 lessons per day over the last 14 days
- **THEN** the profile page shows "behind", a needed pace of 2.0 lessons per day and a recent pace of 1.2

#### Scenario: New learner
- **WHEN** a learner has finished no lesson yet
- **THEN** the profile page shows the needed pace and says that the recent pace will appear after the first lessons

### Requirement: Practice by DELE grading group
The profile page SHALL show how many finished lessons practised each DELE grading group of the target level, and SHALL warn when one group has had no practice in the last 28 days, because the exam does not let one group compensate for the other.

#### Scenario: One group not practised
- **WHEN** a learner with target B2 finished 30 lessons in the last 28 days, all practising reading or writing
- **THEN** the profile page shows 30 lessons for group 1 and 0 for group 2
- **AND** it warns that listening and speaking have not been practised
