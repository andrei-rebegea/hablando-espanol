# Design

## Context

The measured approach lives in test code (`Answerer`): all lessons in the system message (about 20,500 tokens, context 40,960), rounds with the tool `conjugate_verb`, then one request with a forced JSON format. The writing feature has its own Ollama client with a context of 4,096. Ollama loads the model again when the context size changes: about 17 seconds. See [the results](../../../docs/technical-decisions/ai/lessons-in-context.md).

## Goals / Non-Goals

**Goals:** ask as measured; let the learner check what code can check; keep the two AI pages fast one after the other.

**Non-Goals:** follow-up questions, retrieval, streaming the answer word by word, judging whether an explanation is true.

## Decisions

**1. Move the measured code, do not copy it.** The instructions, tool, rounds and parsing move from the benchmark to a new module `questions`; the benchmark calls them. A copy could drift from what was measured. The other situations stay in the test code. After the move, the first set runs once more: the scores must meet the limits, with at most one right answer fewer.

**2. A small module `llm` for the connection.** It holds the address, time limits and availability of Ollama, for `writing` and `questions`. The setting `hablando.writing.url` becomes `hablando.ollama.url`. Alternative: `questions` depends on `writing`, which would tie two unrelated features together.

**3. One context size, if corrections stay as good.** Measure corrections once with 40,960 on the 40 newer sentences (about a minute). Adopt it for both if no correct sentence changes, at most one fewer mistake is fixed, and the median stays under 3 seconds. Otherwise each page keeps its size and loads the model when it opens, and the first answer after switching takes longer.

*Measured:* 23 of 25 fixed, 0 of 15 changed, median 1.5 seconds, the same as with 4,096. Adopted for both.

**4. Load when the page opens.** Opening the page starts loading in the background, as the writing page does, with the lessons included, so that they are already read when the question arrives. The page shows that it is working.

The model always receives the lessons with *vosotros*, because that was measured. Learners who do not use it get tables without it.

**5. Check forms by code.** The words between asterisks in the answer are split into groups of up to three words, so that compound forms are found whole, longest first. `recognise` gives the readings, `regularised` the warnings. Endings such as *-íamos* are skipped. This would not have marked *habíamos llegado* as wrong, but it shows "nosotros" next to it. Whether a translation is right cannot be checked, so the page does not use a green mark.

**6. Tables from recorded calls.** The verbs and tenses that the model asked for are saved with the question, and the tables are generated from them. With more than two tenses the table starts closed.

**7. Safe output.** The answer is escaped; only asterisks become emphasis. The tool only reads, so a strange question can produce a strange answer but change nothing.

**8. Saved like sentences.** Table `grammar_question` with `ON DELETE CASCADE` on the profile. States: answered, partly, not in lessons, waiting. The raw answer is kept for later review.

## Risks / Trade-offs

- [A false explanation sounds right] → sources, listed forms, a visible notice and reporting; at least two of 47 scored answers had one in the experiment
- [The model names a wrong lesson] → the link lets the learner see it; only existing lessons are linked
- [Listed forms look like approval] → the heading says what they are, not that they are right
- [The larger context uses more graphics memory and slows corrections] → decision 3 measures it first
- [New lessons outgrow the context] → a test fails when the lessons take more than 32,000 tokens by a cautious estimate

## Migration Plan

One new table; existing data is untouched. Whoever has set `hablando.writing.url` must rename it; the development guide says so.
