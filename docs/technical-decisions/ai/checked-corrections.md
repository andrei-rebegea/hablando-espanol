---
type: Technical Decision
title: "Checking the corrections of an LLM"
description: "The model proposes a correction; code finds what changed, checks verb forms and says how far each change can be trusted."
tags: [llm, ollama, spring-ai, evaluation, conjugation]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T18:15:00Z" }
---

# Checking the corrections of an LLM

## Challenge

Learners write their own sentences and a [local model](local-model-benchmark.md) corrects them. The model is good, but not always right, and the learner cannot tell when it is wrong. Its mistakes should be caught where possible, and the page should not claim more certainty than there is.

## Decision

The model proposes and code decides what can be decided. Everything the model says about its own correction is treated as a hint.

| Question | Answered by |
|---|---|
| What is the corrected sentence, and why? | the model |
| Which words changed? | a comparison of the two sentences |
| Is the new verb form real? Which verb, tense and person? | the [conjugation engine](../algorithms/conjugation-engine.md) |
| What kind of mistake is it? | code where it can tell, otherwise the model |
| Did the model miss an invented verb form? | the conjugation engine |

## How it works

```
sentence --> model --> corrected sentence --> comparison --> changed parts
                              |                                   |
                              v                                   v
                     invented verb forms?              verb form in the engine?
                              |                         |          |         |
                              v                         v          v         v
                            hint                    confirmed  uncertain  not checked
```

- **Confirmed:** the engine recognises the new form. The page shows its verb, tense and person from the engine.
- **Uncertain:** the engine knows the verb, but the form is not one of its forms. The learner is warned.
- **Not checked:** prepositions, articles, word order. The page shows no verified mark.

**Invented forms.** Learners often conjugate an irregular verb as if it were regular: *dormieron* for *durmieron*. The engine builds these regular versions of its irregular verbs and recognises them. This catches a mistake that the model accepted in the benchmark. Some invented forms are real words (*jugo* is juice), so a reviewed list excludes them.

**Saved for later.** Each mistake is stored with its category, and verbs with infinitive, tense and person, in the same terms as the drills. Mistakes in written sentences do not enter the [spaced repetition](../algorithms/spaced-repetition.md) yet: first, real use should show how reliable the corrections are. Learners can report a correction that seems wrong, which removes it from the counts.

**Without the model** the sentence is saved and can be corrected later. The rest of the application does not depend on Ollama.

## What was learned

- **A check can raise false alarms too.** For *vi a tu hermana* the model names the verb *ver*, although the change is the preposition *a*. The first version of the check compared *a* with the forms of *ver* and called a good correction uncertain. It also confirmed *para* as a form of *parar*. Small words are now never read as verbs. A test runs the check over the stored benchmark answers, and no accepted correction may be uncertain.
- **Neighbouring mistakes merge.** From *veo tu* to *vi a tu* the comparison sees one change, but there are two mistakes. Small words added at the edge of a change are split off.
- **"No mistake found" is not "correct".** The page says only the first, and leaves it out when there is a hint.

## Results

On the stored benchmark answers, the saved category was right for 48 of 49 fixed sentences, and for 23 of 23 on the newer set. The code rules were adjusted while looking at these same sentences, so expect less on real ones.

In a trial with the real model, a correction took about 1 to 3 seconds once the model was loaded. Loading it made the first one take about 9 seconds, so opening the writing page now loads the model in advance.

## Alternatives rejected

- **Asking the model what it changed.** Its list can disagree with its own sentence.
- **A second LLM as checker.** Slower, and it could share the same blind spots.
- **Hiding uncertain corrections.** They are often partly useful, and hiding them would also hide how reliable the model is.

## Trade-offs

- Prepositions, articles and word order rest on the model alone.
- A confirmed form exists, but may still be the wrong choice in that sentence.
- Sentences with several mistakes were not measured. In the trial, the model fixed *ellos comió* but left *Ayer he cocinado* in the same sentence, where Spain uses *cociné*.

## Code and tests

- [CorrectionChecker](../../../src/main/java/dev/hablandoespanol/writing/internal/CorrectionChecker.java) and [its tests](../../../src/test/java/dev/hablandoespanol/writing/internal/CorrectionCheckerTest.java)
- [FormIndex](../../../src/main/java/dev/hablandoespanol/conjugation/internal/FormIndex.java), which finds verbs from written forms, and the [excluded words](../../../src/main/resources/conjugation/real-words.txt)
- [OllamaSentenceCorrector](../../../src/main/java/dev/hablandoespanol/writing/internal/OllamaSentenceCorrector.java) and [WritingPagesTest](../../../src/test/java/dev/hablandoespanol/writing/WritingPagesTest.java)
