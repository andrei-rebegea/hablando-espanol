# dele-exam-structure Specification

## Purpose

Describes the structure of the DELE B1, B2 and C1 exams (tests, tasks, skills, grading groups and pass rule) as data with recorded sources, so that lessons can be tagged with what they prepare for and progress can be judged the way the exam judges it.

## Requirements

### Requirement: Exam structure per level
The system SHALL describe the DELE B1, B2 and C1 exams. For each level it SHALL list the four tests, and for each test: its name, the skills it assesses (reading, listening, writing, speaking), its duration, its preparation time if any, its points (25) and its tasks.

#### Scenario: DELE B2 tests
- **WHEN** the structure of DELE B2 is requested
- **THEN** it lists four tests: reading comprehension (70 minutes), listening comprehension (40 minutes), written expression and interaction (80 minutes) and oral expression and interaction (20 minutes plus 20 minutes of preparation)
- **AND** each test is worth 25 points

#### Scenario: Tasks of the B2 reading test
- **WHEN** the tasks of the DELE B2 reading test are requested
- **THEN** there are four tasks, and the fourth is a text with gaps where the candidate chooses one of three options for each gap

### Requirement: Stable task identifiers
Every task SHALL have a unique, stable identifier of the form `<level>.P<test>.T<task>`, for example `B2.P1.T4`, so that other data can refer to it.

#### Scenario: Looking up a task
- **WHEN** the task `B2.P1.T4` is requested
- **THEN** the gap-filling task of the B2 reading test is returned

#### Scenario: Unknown task
- **WHEN** the task `B2.P9.T1` is requested
- **THEN** the system reports that no such task exists

### Requirement: Grading groups
The system SHALL group the tests of each level into two grading groups as the exam does. For B1 and B2, one group SHALL be reading and written expression, and the other listening and oral expression.

#### Scenario: B2 groups
- **WHEN** the grading groups of DELE B2 are requested
- **THEN** group 1 contains reading comprehension and written expression
- **AND** group 2 contains listening comprehension and oral expression

### Requirement: Pass rule
Given a score for each test of a level, the system SHALL return APTO when the total is at least 60 out of 100 and each grading group reaches its minimum (30 out of 50 for B1 and B2), and NO APTO otherwise. A high score in one group SHALL NOT compensate a low score in the other.

#### Scenario: Pass
- **WHEN** the B2 scores are reading 18, writing 15, listening 16 and speaking 17
- **THEN** the result is APTO

#### Scenario: No compensation between groups
- **WHEN** the B2 scores are reading 25, writing 24, listening 14 and speaking 14
- **THEN** the total is 77 but group 2 has 28 out of 50
- **AND** the result is NO APTO

### Requirement: Sources and verification status
Every level, test and task entry SHALL record the source it was taken from and whether it was verified against an official Instituto Cervantes document. The system SHALL be able to list all unverified entries.

#### Scenario: Listing unverified entries
- **WHEN** the unverified entries are requested
- **THEN** every entry not verified against an official document is listed with its source

### Requirement: Original descriptions only
Task descriptions SHALL be written for this project and SHALL NOT contain texts, recordings or items copied from official exam materials.

#### Scenario: Task description
- **WHEN** the description of any task is shown
- **THEN** it describes the type of task in the project's own words
