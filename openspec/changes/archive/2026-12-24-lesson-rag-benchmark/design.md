# Design

## Context

Checked on 2026-12-24:

- There are 46 lessons with 204 rules. Rules and examples have about 33,000 characters, plus the conjugation tables. All of it probably fits in one request to the model.
- The lessons are in Romanian with Spanish examples. They cover verbs only: *por* and *para*, diminutives, comparatives, the gerund and the imperfect subjunctive are not explained.
- The database image offers pgvector 1.0.0, a Romanian text search configuration and `unaccent`.
- The computer has 16 GB of graphics memory. `gemma4:26b` alone does not fit completely (75% in the earlier benchmark), so a second model competes with it.
- A web search found no comparison of embedding models for Romanian, so public rankings cannot decide this.

- The owner's five questions show that a single right lesson is often not enough:

| Question | In the lessons |
|---|---|
| When do I need the subjunctive? | spread over b1-08, b1-13, b1-14 and b1-15 |
| Which irregular verbs share the same forms, and in which tenses? | *ser* and *ir* in the indefinido, a2-15 |
| How do Romanian tenses correspond to the Spanish ones? | only in part: a2-19, a2-22, b1-14, b1-15 |
| When do *donde*, *cuando*, *que* take an accent? | not explained |
| "To have" in all tenses? | scattered over many tables; the conjugation engine has all forms, of *tener* and *haber* |

Two kinds of model are involved. An **embedding model** turns a text into numbers, so that texts with a similar meaning can be found; it writes nothing. The **answering model** reads the lessons found and writes the answer.

## Goals / Non-Goals

**Goals:** know whether search is needed at all, which search is enough, and whether the current model can be trusted with answers; reuse the approach of the correction benchmark.

**Non-Goals:** the best possible search quality; comparing many answering models.

## Decisions

**1. Two steps, measured separately.** Search first, which takes seconds and needs no answering model; then answers, only with the best search. Measuring only the final answer would not show which part failed.

**2. Search candidates.**

| Search | Size | Note |
|---|---|---|
| Words: PostgreSQL text search, Romanian, without diacritics | none | the simplest baseline; runs on the real database with Testcontainers |
| `embeddinggemma` | 622 MB | smallest context (2K), enough for one lesson |
| `qwen3-embedding:0.6b` | 639 MB | |
| `bge-m3` | 1.2 GB | |
| `qwen3-embedding:4b` | 2.5 GB | shows whether size helps |
| Combined | – | words plus the best model, by reciprocal rank fusion |

Three and five lessons per question are compared, because some questions need several.

Each model gets the query and document prefixes that its documentation asks for. The 8B version is left out: it would push the answering model out of the graphics memory.

**3. Two ways to cut the text:** a whole lesson, or one rule with the lesson title. A hit on a rule counts for its lesson, and the model always receives the whole lesson. The lessons are short, so no other splitting is tried.

**4. Vectors are compared in memory.** With at most a few hundred texts an exact comparison is immediate, and an index would change nothing. Whether the application stores vectors in pgvector is decided with the feature.

**5. `gemma4:26b` answers in four situations.**

| Situation | Shows |
|---|---|
| No lessons | what the model already knows, and what it invents |
| The lessons found | the RAG approach |
| All lessons | whether search is needed |
| The lessons found, and the engine as a tool | whether questions about forms should go to code instead of text |

The tool is the same as `conjugate_verb` of the MCP server. `gemma4:26b` declares support for tools; how well it uses them is part of the test.

Without lessons, the model is asked to refuse when it is not sure. The answer is structured: whether the lessons answer the question, the answer in Romanian, and the ids of the lessons used.

**Added after the first run:** all lessons together with the engine. The first version of the instructions showed that all lessons work better than the lessons found, so the engine had to be measured there too. The choice was then made by the rules fixed before.

**6. Other models only if needed.** If `gemma4:26b` misses a limit, the instructions are improved once. If that is not enough, `gemma4:12b` and `qwen3.5:9b`, already installed, are tried.

**7. Facts instead of a judge.** Each question lists what a right answer must contain, for example *podéis*, in accepted wordings. A second language model as judge was rejected again: its mistakes would be hidden in the score.

**8. The second question set** is run once, with the final settings. The five questions of the owner are in the first set, because they already changed this plan. More questions from the owner, written without looking at the lessons, would go into the second set: the assistant that wrote the lessons tends to repeat their words.

**9. Memory is measured as it will be used.** Times for the RAG situation include finding the lessons, with both models loaded. If they slow each other down, the embedding model runs on the processor.

## Risks / Trade-offs

- [The same assistant writes lessons, questions and expected facts] → second set, questions from the owner, stated in the results.
- [A list of facts misses true answers or accepts false ones] → review of every unmatched answer; a sample is read in full.
- [With 45 questions, one question is about 2 percentage points] → a more complex approach must win by at least 3 questions.
- [All lessons in one request are too slow] → the run stops after 5 minutes and the report says so.
- [The result says that RAG is not needed] → this is a valid result, and is documented as one.
