# Design

## Decisions

- **FSRS-6 with its default parameters and 90% target retention.** It models how likely a learner is to remember something, and its parameters can later be fitted to real answers. The formulas are implemented here and tested against values produced by the reference Python package (`fsrs` 6.3.4, open-spaced-repetition, MIT). No code is copied.
- **A review card is a lesson, a tense and a person.** Single forms would make over a thousand cards and train sentences instead of rules; tense and person alone would mix regular and irregular verbs.
- **Missed verbs live inside the card.** For each verb a card knows whether its latest answer was missed. A due card asks every missed verb, or, when there is none, the verb asked longest ago. This works the same for regular and irregular lessons, without marking lessons.
- **The schedule is computed, not stored.** Replaying the recorded answers through FSRS gives the state of every card. Old answers count without a migration, and a change of parameters applies to the whole history. A learner has at most tens of thousands of answers, so replaying them per request is cheap.
- **Ratings:** correct = Good, wrong accents only = Hard, another form or wrong = Again. "Easy" is not used because the answer alone cannot show it.
- **Whole days in the application's time zone.** An interval is at least one day, so nothing comes back twice on the same day.
- **Reviews reuse the drill** (checking, feedback, translation) and publish `AnswerChecked` with the lesson of each item, but never `DrillFinished`, because no lesson was finished.

## Risks / Trade-offs

- [A missed verb usually has one sentence per person in its lesson, so that sentence comes back] → More sentences can be added to the content files; cards without missed verbs do rotate.
- [Default parameters come from flashcards, not conjugation] → They can be fitted when there are enough answers.
