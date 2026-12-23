# learner-profiles Specification

## Purpose

Lets several people learn on the same local installation, each with their own level, goal and progress, without accounts or passwords, while keeping the way the current learner is chosen replaceable by login later.

## Requirements

### Requirement: Create a profile
The system SHALL let a user create a learner profile with a display name, a self-assessed current level (A1, A2, B1 or B2), a target level (B1, B2 or C1), a target date and a "Castilian Spanish with vosotros" option. The Castilian option SHALL be on by default.

#### Scenario: Profile with defaults
- **WHEN** a user creates a profile named `Andrei` with current level A2, target B2 and target date 2027-12-31, without touching the Castilian option
- **THEN** the profile is saved with those values
- **AND** its Castilian option is on

### Requirement: Valid level, target and date
The system SHALL reject a profile whose target level is not above its current level, whose target date is not in the future, or whose display name is empty or already used by another profile (ignoring case and surrounding spaces).

#### Scenario: Target not above current level
- **WHEN** a user creates a profile with current level B1 and target B1
- **THEN** the profile is not saved and the user is told the target must be above the current level

#### Scenario: Target date in the past
- **WHEN** a user creates a profile with a target date before today
- **THEN** the profile is not saved and the user is told the date must be in the future

#### Scenario: Duplicate name
- **WHEN** a profile named `Andrei` exists and a user creates a profile named ` andrei `
- **THEN** the profile is not saved and the user is told the name is already used

### Requirement: Choose who is learning
The system SHALL show a "who is learning today?" screen listing all profiles. Choosing a profile SHALL make it the current profile for the rest of the user's session, without asking for a password.

#### Scenario: Choosing a profile
- **WHEN** two profiles exist and the user chooses `Andrei` on the chooser screen
- **THEN** the following pages show Andrei's lessons and progress

#### Scenario: Switching profile
- **WHEN** the current profile is `Andrei` and the user goes back to the chooser and chooses `Maria`
- **THEN** the following pages show Maria's lessons and progress

### Requirement: First start
When no profile exists, the system SHALL send the user to profile creation instead of the chooser.

#### Scenario: Empty installation
- **WHEN** a user opens the application and no profile exists
- **THEN** the profile creation form is shown

### Requirement: Pages need a current profile
Pages that show or record learner data SHALL require a current profile. Without one, the system SHALL send the user to the chooser.

#### Scenario: No profile chosen
- **WHEN** a user opens the lessons page in a session where no profile was chosen
- **THEN** the user is sent to the chooser screen

### Requirement: Edit a profile
The system SHALL let the user change the current profile's display name, current level, target level, target date and Castilian option, with the same validation as creation. Recorded progress SHALL be kept.

#### Scenario: Raising the current level
- **WHEN** the current profile has level A2 with recorded progress and the user changes the level to B1
- **THEN** the profile has level B1
- **AND** its recorded progress is unchanged

### Requirement: Delete a profile
The system SHALL let the user delete a profile after an explicit confirmation. Deleting a profile SHALL delete its recorded progress and SHALL NOT affect other profiles.

#### Scenario: Deleting one of two profiles
- **WHEN** profiles `Andrei` and `Maria` both have progress and the user confirms deleting `Maria`
- **THEN** `Maria` and her progress no longer exist
- **AND** `Andrei` and his progress are unchanged

### Requirement: Data isolation between profiles
Learner data recorded for one profile SHALL never be shown for, or counted in the statistics of, another profile.

#### Scenario: Separate statistics
- **WHEN** `Andrei` finished 3 lessons today and `Maria` finished none
- **THEN** Maria's profile page shows 0 lessons today

### Requirement: Romanian user interface
All user interface texts SHALL be in Romanian and SHALL come from localization files, not from text written in the code or templates.

#### Scenario: Chooser in Romanian
- **WHEN** the chooser screen is shown
- **THEN** its title and buttons are the Romanian texts defined in the localization files
