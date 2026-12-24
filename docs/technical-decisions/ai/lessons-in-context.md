---
type: Technical Decision
title: "Answering from the lessons without retrieval"
description: "Three ways of giving lessons to a local model were measured; all 46 lessons at once, plus the conjugation engine as a tool, beat retrieval."
tags: [llm, rag, embeddings, ollama, evaluation, tool-calling]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-24T21:45:00Z" }
---

# Answering from the lessons without retrieval

## Challenge

A learner should be able to ask a grammar question in Romanian and get an answer that comes from the lessons and names them. The usual design is retrieval-augmented generation (RAG): search for the right lessons, then give them to the model. But there are only 46 short lessons. Is the search needed at all, and does the model admit when the lessons have no answer?

## Decision

Give `gemma4:26b` **all lessons in every request** (about 20,500 tokens) and the [conjugation engine](../algorithms/conjugation-engine.md) as a tool. Do not build a vector index now.

The page "Întreabă" ("Ask") works this way. It adds [what code can check](#in-the-application).

## How it was measured

- **97 questions in Romanian**: 66 for development, five of them from the owner, and 31 kept for one final check. They cover answers in one lesson, in several lessons, in verb forms, only in part, or not in the lessons.
- **Limits fixed before the first run:** at most 1 of 15 unanswerable questions answered, at least 85% of answers with the required facts, at most 10% refused, at least 90% with a right source, and a median of at most 10 seconds.
- **The simplest approach that meets the limits wins**, unless a more complex one gets at least three more answers right.
- **No LLM as judge.** Each question lists the facts that an answer must contain.

## Finding the right lesson

Twenty searches ran on the 47 answerable questions of the first set. A selection:

| Search | Right lesson in the first 3 | Meets the limits |
|---|---|---|
| words, PostgreSQL ranking | 35 | no |
| words, BM25 | 41 | no |
| **meaning, `embeddinggemma`, single rules** | **43** | **yes** |
| meaning and BM25, `qwen3-embedding:0.6b`, whole lessons | 44 | yes |

The 621 MB `embeddinggemma` was chosen for the next step: one more lesson found did not justify a combined search. The model received five lessons, because questions that need several lessons were covered better with five than with three.

## Answering

Results on the first set, with 47 answerable and 16 unanswerable questions. All rows use version 2 of the instructions, except the first, which was run only with version 1:

| The model receives | Right | Unanswerable, but answered | Median | Limits |
|---|---|---|---|---|
| nothing | 38 | 16 | 2.1 s | missed |
| 5 lessons found | 41 | 1 | 2.4 s | met |
| 5 lessons found, engine | 41 | 0 | 4.3 s | stopped at 5 minutes, after 65 of 66 questions |
| all lessons | 44 | 1 | 1.4 s | met |
| **all lessons, engine** | **47** | **0** | 3.7 s | **met** |

The chosen approach then ran once on the new questions: 21 of 21 right, and all 10 unanswerable ones refused.

Without lessons, an answer to an "unanswerable" question is not necessarily false; it just has no lesson behind it. But some answers were plainly wrong: the model said with confidence that *supe* ("I found out") is the plural of *sopa* ("soup").

## Right facts do not make a true answer

The automatic score looks for facts, so it is too kind. Claude read every answer of the chosen approach: at least two that were scored as right also state something false, and others have a wrong detail or name the wrong lesson. The [review](../../../src/test/resources/benchmark/lessons/results/review.md) lists them. The limits are still met after subtracting them.

The owner, a native Romanian speaker, also compared eight pairs of answers without knowing which one was written with the lessons. The answer without lessons was preferred four times, the one with lessons three times, and one pair was equal. **So the lessons did not make answers clearer.** One preferred answer was false: it translated "ajunsesem" ("I had arrived") as *habíamos llegado* ("we had arrived"). A learner cannot see such a mistake, which is why facts are checked separately from clarity.

## In the application

![A question about "ajunsesem" with its answer and a conjugation table from the engine](../../images/questions.png)

The false answer that the owner preferred shaped the page. It helps the learner to check, instead of only showing the answer:

- **Verb forms are explained by the engine.** For *habíamos llegado* the list says "llegar, pluscuamperfecto, nosotros". Code cannot know that "I" was asked for, so nothing is marked as verified, but the learner can see the wrong person.
- **Tables come from the engine**, for the verbs and tenses that the model asked it about.
- **Forms that do not exist** are pointed out, with the right form.
- **Sources are links.** Lessons that do not exist are dropped, and an answer without any source says so.
- **Questions that the lessons do not answer** are kept and can be listed, which shows which lessons are missing.

The application and the benchmark share the same code and instructions. After the code moved from the benchmark into the application, the build check refused it: one blank line had been lost in the instructions. With the exact text restored, a new run gave the same scores, 47 of 47 and no invented answer.

Corrections and answers use one context size, because changing it reloads the model. With the larger size, corrections were as good as before on the 40 newer sentences (23 of 25 fixed, none of the 15 correct ones changed, median 1.5 seconds).

## What was learned

- **Small content can make retrieval unnecessary.** Search can miss a lesson; giving all of them cannot.
- **A model does not always use its tool.** It rarely called the engine until the instructions told it to decide first whether the question asks for verb forms.
- **Instructions can break the format.** Romanian quotation marks inside the answer broke the JSON, so Spanish words are now marked with asterisks.
- **The first question is slow.** It took about 17 seconds with the model not loaded, and 2 seconds for the next one. Changing the context size also reloads the model.

## When retrieval becomes worthwhile

When the lessons no longer fit comfortably in one request, or when longer texts are added. The measured search is then the starting point, and pgvector is already part of the [database](../architecture/persistence.md).

## Trade-offs

- The AI assistant wrote the lessons, most of the questions, the expected facts and the review. No native Spanish speaker has checked them.
- The combination of all lessons and the engine was added after the first results. The rule for choosing was not changed, and the final questions had not been used.
- Each question is answered on its own; conversations were not measured.
- Stability was hardly measured: one repeated run gave the same scores. Eight pairs are too few to rank clarity.
- Of three questions that the lessons answer only in part, the chosen approach handled one as expected.

## In the code

- [Instructions](../../../src/main/java/dev/hablandoespanol/questions/internal/AnswerInstructions.java), [the rounds with the engine](../../../src/main/java/dev/hablandoespanol/questions/internal/LessonModel.java) and [the checks of an answer](../../../src/main/java/dev/hablandoespanol/questions/internal/AnswerChecker.java)
- [ApplicationAnswersTest](../../../src/test/java/dev/hablandoespanol/benchmark/lessons/ApplicationAnswersTest.java), the check that the application answers as it was measured

The benchmark runs only on request; its scoring tests are part of every build.

- [Questions](../../../src/test/resources/benchmark/lessons/questions.yaml) and [new questions](../../../src/test/resources/benchmark/lessons/questions-new.yaml)
- [Search report](../../../src/test/resources/benchmark/lessons/results/questions/search.md), [answers](../../../src/test/resources/benchmark/lessons/results/questions/answers.md) and [answers to the new questions](../../../src/test/resources/benchmark/lessons/results/questions-new/answers.md)
- [The compared situations](../../../src/test/java/dev/hablandoespanol/benchmark/lessons/Answerer.java), [scoring](../../../src/test/java/dev/hablandoespanol/benchmark/lessons/Scoring.java) and [its tests](../../../src/test/java/dev/hablandoespanol/benchmark/lessons/LessonRagScoringTest.java)
