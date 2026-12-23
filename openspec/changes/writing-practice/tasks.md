# Tasks

## 1. Conjugation

- [ ] 1.1 Add the lookup from a written form to verb, tense and person; verify with unit tests for the scenarios of "Recognising a written form", and that every form of the catalog finds its own verb
- [ ] 1.2 Add the recognition of regularised forms with the reviewed list of words to ignore; verify the "dormieron" and "jugo" scenarios, and that no verb form in the lesson sentences or the correct benchmark sentences is reported

## 2. Model and measurements

- [ ] 2.1 Move the Ollama client to the new `writing` module and let the benchmark use it; verify that stored answers score exactly as before and that the module test passes
- [ ] 2.2 Add version 5 of the instructions with categories, and the category measure in the report; verify with unit tests, then run `gemma4:26b` on both sets (about 3 minutes)
- [ ] 2.3 Accept or reject version 5 by the rule in the design, and add the build check for measured instructions; verify that the check fails for a version without results

## 3. Checked corrections

- [ ] 3.1 Compare original and corrected sentence, check verbs with the engine and set the categories; verify the scenarios of "Verbs checked by the conjugation engine" with unit tests and with all stored benchmark answers
- [ ] 3.2 Add the hint for invented forms; verify the "Mistake missed by the model" scenario

## 4. Saving

- [ ] 4.1 Add the migration and save sentences and mistakes; verify on the real database, including the deletion of a profile
- [ ] 4.2 Save a sentence when the model fails and correct it later; verify with a stopped server, a slow server and an unusable answer

## 5. Pages

- [ ] 5.1 Add the writing page and its links from the lesson and the drill summary, with Romanian texts; verify with page tests, including a text that is too long and a page without JavaScript
- [ ] 5.2 Add reporting and the page with the overview of mistakes; verify counts, the category filter and that another profile sees nothing
- [ ] 5.3 Check the pages with the real model at 1920 px and 800 px, and with Ollama unreachable; verify with screenshots

## 6. Finish

- [ ] 6.1 Update `docs/technical-decisions` (new page on checked corrections, benchmark page, index, log) and the README; verify with the OKF validator and the link check
- [ ] 6.2 Run the full build without access to Ollama; verify that it passes
