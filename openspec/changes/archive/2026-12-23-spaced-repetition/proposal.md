# Proposal

## Why

Lessons are practised once and then forgotten. The recorded answers already show what a learner keeps getting wrong (for example the *vosotros* forms), but the application does not bring those forms back.

## What Changes

- A daily review brings back what the learner is about to forget: a tense and person of a lesson, scheduled with the FSRS memory model.
- The verbs that were missed are remembered and asked again first, which matters most for irregular verbs.
- The lessons page shows how many exercises are due today, before the next lesson. The review can be done on its own.
- A page lists the verbs to watch and the date of the next review.
- Answers recorded before this change count from the start.

Out of scope: fitting the FSRS parameters to a learner's own answers; counting reviews in the lesson statistics.

## Capabilities

### New Capabilities
- `spaced-repetition`: scheduling, the daily review and the verbs to watch.

### Modified Capabilities
<!-- None: drills keep their behaviour. -->

## Impact

- New module `review`, depending on `curriculum`, `drills`, `profile` and `progress`; `web` depends on it.
- `drills`: the drill service and the attempt become public API, and every item carries its lesson.
- No database changes. No LLM.
