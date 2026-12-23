# Design

## Decisions

- **Written sentences, each with a fixed person.** Combining sentence frames with any person would give more variety, but the translation could not be exact and some combinations are not correct Spanish. Each lesson has 24 sentences and a drill uses 15 of them, so repeating a lesson brings different ones.
- **Written by hand, not by a local LLM.** The learner cannot be expected to notice mistakes in generated Spanish.
- **One line per sentence** (`person verb [tense] | Spanish | Romanian`), which keeps over a thousand sentences readable and easy to correct. The verb form is not in the file: the conjugation engine provides it.
- **The pronoun is hidden when the sentence names its subject** ("Mi padre ___"). Otherwise it is shown right before the blank, so the loader rejects "no" and object pronouns in that position.
- **Translation after the answer**, because it would otherwise reveal the tense and the person.

## Risks / Trade-offs

- [Learners may memorise sentences after many repetitions] → More lines can be added to a lesson without code changes.
- [Sentences and translations cannot be fully checked automatically] → Startup checks cover the structure, verbs, tenses, persons and coverage; wording errors are fixed in the file.
