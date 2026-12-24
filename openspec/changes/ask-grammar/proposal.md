# Proposal

## Why

Learners have grammar questions that no exercise answers. The [experiment](../archive/2026-12-24-lesson-rag-benchmark/proposal.md) showed that the local model answers them well from the lessons, but also that a false answer can sound more convincing than a true one: the owner preferred *habíamos llegado* for "ajunsesem" (it is *había llegado*). The page must therefore help a learner to check an answer, not only show it.

## What Changes

- A page **"Întreabă"**, in the menu and linked from every lesson. The learner asks one question and gets a short answer in Romanian.
- **Sources:** links to the lessons that the answer names, or a clear "nu apare în lecții".
- **Verb forms from the engine:** the forms in the answer are listed with infinitive, tense and person ("había llegado: llegar, pluscuamperfecto, yo / él"), and complete tables come from the engine, not from the model.
- **Saved questions** per profile, with "Răspunsul pare greșit". Questions that the lessons do not answer show which lessons are missing.
- Without Ollama the question is kept and can be answered later. Everything else works as before.
- The application asks exactly as the measured approach did: all lessons, the engine as a tool, version 2 of the instructions. The benchmark uses the same code.

Not included: conversations with follow-up questions (not measured), search in the lessons (not needed), new lessons, and questions through MCP.

## Capabilities

### New Capabilities
- `grammar-questions`: answers a learner's grammar questions from the lessons, with sources, checked verb forms and an honest refusal

### Modified Capabilities

None.

## Impact

- New module `questions`, with one migration for the saved questions
- The connection to Ollama moves out of `writing` into a small shared module; its address becomes one setting for both features
- Corrections may use a larger context, if a measurement shows no loss, so that the model is not reloaded between the two pages
- No new dependency and no download
