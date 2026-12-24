# Proposal

## Why

Learners have grammar questions while they study, and the application only answers them if they know which lesson to open. A local model could answer from the lessons (retrieval-augmented generation, RAG), but two things are unknown: how to find the right lesson for a question in Romanian, and whether `gemma4:26b`, measured only on correcting sentences, answers truthfully and admits when the lessons do not cover something.

## What Changes

- **A set of questions** in Romanian: answered by one lesson, by several, only in part, or not at all, and questions that ask for verb forms. Five come from the owner.
- **A comparison of ways to find the lesson:** by words, by meaning with four small local embedding models, and both combined.
- **A test of `gemma4:26b` as the author of the answers**, in four situations: without the lessons, with the lessons that the search found, with all lessons at once, and with the lessons found plus the conjugation engine as a tool. All lessons together are short, so it is possible that no search is needed.
- **Limits fixed before the results are known**, and a written decision: which approach to build, or none.

Out of scope: the page where learners ask questions. It gets its own proposal after the results, because its design depends on them. Also out of scope: new lessons, material from other sources, and access over MCP.

## Capabilities

### New Capabilities

- `lesson-answer-benchmark`: how finding lessons and answering questions from them is measured, and which limits an approach must meet before learners see its answers.

### Modified Capabilities

None.

## Impact

- Test code, question files and stored results; the normal build still needs no model
- The text form of a lesson, now private to the MCP server, moves to the public API of `curriculum`, so that both use the same text
- Four embedding models to download, about 5 GB; `gemma4:26b` is already installed
- A new page in `docs/technical-decisions`
