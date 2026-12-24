# Tasks

## 1. Shared connection and measured code

- [x] 1.1 Move the Ollama connection into a module `llm` with one address setting; verify that the writing and module tests pass, also with Ollama unreachable
- [x] 1.2 Move instructions, tool, rounds and parsing of the chosen approach into the module `questions` and let the benchmark use them; verify with unit tests for parsing and tool errors
- [x] 1.3 Run the first question set once with the moved code (under 5 minutes); verify the limits and at most one right answer fewer
- [x] 1.4 Add the build checks for a measured model and for the size of all lessons; verify that a changed model name fails the build
- [x] 1.5 Measure corrections with the larger context (about 1 minute) and decide by design decision 3; record the result

## 2. Questions and checks

- [x] 2.1 Add the table, repository and service with the four states; verify saving, deleting, separation of profiles and the "Ollama stopped" scenario
- [x] 2.2 Implement sources; verify the three scenarios of that requirement
- [x] 2.3 Implement the list of verb forms, warnings and tables; verify the scenarios with "habíamos llegado", "dormieron" and "tener", and that endings give no warning over all stored benchmark answers

## 3. Page

- [x] 3.1 Build the page with form, answer, history, filter, report, delete and retry, with and without JavaScript; verify with page tests, including escaped output
- [x] 3.2 Add the menu entry and the link from each lesson; load the model in the background; verify with page tests
- [x] 3.3 Try the page with the real model on a temporary installation: the owner's five questions and "ajunsesem"; check screenshots at 1920 and 800 pixels

## 4. Finish

- [x] 4.1 Update `docs/technical-decisions` (page, index, log), the README and the development guide; verify with the OKF validator and the link check
- [x] 4.2 Run the full build with Ollama unreachable
