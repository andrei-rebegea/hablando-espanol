# Design

## Context

- The benchmark chose `gemma4:26b` without thinking and with version 3 of the instructions, asked one sentence at a time (`docs/technical-decisions/ai/local-model-benchmark.md`). Its client, `OllamaCorrector`, is in the test sources.
- The same results show what the model gets wrong: it accepted *dormieron*, missed a personal *a*, and used a wrong tense name in an explanation.
- `ConjugationEngine` only generates forms. It has no lookup from a form to a verb. The catalog has more than 580 verbs, and `VerbEntry.regular` can conjugate any verb as if it were regular.
- Every lesson already has a theme and a list of verbs and tenses. Pages are Thymeleaf with htmx.

## Goals / Non-Goals

**Goals:** the learner never sees an unchecked correction presented as certain; data good enough to decide later what enters the review; the same code in the application and the benchmark.

**Non-Goals:** checking prepositions, articles or word order without the model; a dictionary of Spanish.

## Decisions

### One sentence per request

The model was measured on single sentences. Sending a whole text would be a different, unmeasured task, and splitting it would need its own rules. One field per sentence also gives an answer in one or two seconds.

Alternative: one text box, corrected as a whole. More natural, and a later step with its own measurements.

### New module `writing`

It owns the pages, the model client, the checks and its two tables, and depends on `curriculum`, `profile` and `conjugation`. Nothing depends on it. The client moves here from the test sources, so the benchmark measures the code that learners use.

### The model proposes, code decides what is certain

1. The model returns the corrected sentence, the changes and the explanation, as in the benchmark.
2. Code compares the two sentences word by word and finds the changed parts. The model's list only adds the category and the infinitive.
3. Each new verb form is looked up in the engine. The engine's tense and person are shown, never the model's. If a form is ambiguous, the model's reading is used when the engine lists it; otherwise all readings are shown.
4. Each change becomes *confirmed* (the engine recognises the form), *not checked* (no verb involved, or a verb outside the catalog) or *uncertain* (the engine knows the verb and the form is not in its paradigm).
5. Words left in the corrected sentence are compared with the regularised forms.

"Confirmed" means that the form exists, not that the tense is the right choice. The page says "formă verificată", not "corectură verificată".

### Two indexes built from the catalog

One index maps every real form to its verb, tense and person. The other maps forms produced by conjugating irregular verbs as regular ones to the right form, without those in the first index. Both are built on first use and kept in memory.

Some regularised forms are real nouns, such as *jugo* or *cerro*. They go into a small reviewed list of words to ignore. The result is a hint, never an automatic correction, because the list cannot be complete.

Alternative: a Spanish dictionary, to flag any unknown word. It would catch more, but brings licence questions and false alarms with names.

### Categories: code first, model second

Code sets the category when it can: *ser* replaced by *estar*, another tense of the same verb, indicative to subjunctive, a form that does not exist, a difference only in accents. For the rest the model chooses from a fixed list.

This adds a field to the answer, and field order changed results a lot in the benchmark. The new version (5) therefore runs on both sets, about 3 minutes in total. It is used only if it meets the limits, changes none of the 45 correct sentences and fixes at most one sentence fewer than version 3 on each set. Otherwise version 3 stays, and changes that code cannot classify are saved as "other". Version 5 also asks the model not to name tenses in the explanation.

### Save everything, use it later

- `writing_sentence`: profile, lesson, original, corrected, explanation, state (corrected, no mistake found, waiting), hint, reported, model, instructions, raw answer, duration, time.
- `writing_mistake`: sentence, original part, corrected part, category, infinitive, tense, person, check result.

The raw answer allows the checks to be repeated on old sentences when they improve. Tense and person use the same names as `drill_answer`, so the review can use both later. Both tables are deleted with the profile.

Written mistakes do not enter the review yet: first the reported corrections should show how reliable the model is on real sentences.

### Failing softly

The application never contacts Ollama at startup. Opening the writing page asks Ollama in the background to load the model, because the first load takes longer than an answer. A request ends after 60 seconds. On any failure the sentence is saved as waiting and can be retried. The database transaction is not open while the model answers. Model, address and time limit are settings.

## Risks / Trade-offs

- [Real sentences can be longer and have several mistakes; the benchmark has one mistake per short sentence] → The page says corrections can be wrong, reports are counted, and reported sentences can extend the test set, after they are rewritten so that no personal text enters git.
- [The model changes the meaning or the style of a good sentence] → The original always stays visible next to the correction.
- [A learner trusts "no mistake found" too much] → The wording does not claim that the sentence is correct.
- [The second set of sentences is used again to accept version 5] → It is not used to write the instructions, only for one yes-or-no decision.
- [18.7 GB of model in memory] → Ollama frees it 10 minutes after the last sentence.
- [Two learners write at the same time] → Ollama answers one after the other; the page shows that it is working.

## Migration Plan

One Flyway migration adds two tables; no existing table changes. To go back, remove the module and drop the tables.
