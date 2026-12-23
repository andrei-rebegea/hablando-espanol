# Spec Delta

## ADDED Requirements

### Requirement: Categories measured
When a model gives a category for each mistake, the report SHALL show, for the sentences it fixed, how many mistakes got the category of the test set.

#### Scenario: Wrong category
- **WHEN** a model fixes a missing personal `a` and calls it an article mistake
- **THEN** the sentence counts as fixed and its category as wrong

### Requirement: The application uses measured instructions
The application SHALL use a model, instructions and answer format for which complete results on both sets of sentences are stored, and which meet the limits. The build SHALL fail when this is not the case, without calling a model.

#### Scenario: Instructions changed without measuring
- **WHEN** the instructions used by the application have no stored results
- **THEN** the build fails and names the missing results
