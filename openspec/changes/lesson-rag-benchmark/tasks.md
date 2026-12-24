# Tasks

## 1. Questions and scoring

- [x] 1.1 Move the text form of a lesson to the public API of `curriculum`; verify that the MCP and module tests still pass
- [x] 1.2 Write the first set (45 answerable, 15 unanswerable) and the second (20 and 10), of all kinds, with the five questions of the owner in the first; verify the "Incomplete question" scenario, that each fact appears in a named lesson, and that no lesson explains the unanswerable topics
- [x] 1.3 Implement scoring and the report; verify the scenarios "Invented answer", "Source that was not given" and "Right lesson not found", and the limits, with unit tests

## 2. Finding the lesson

- [x] 2.1 Download the four embedding models (about 5 GB); verify that each returns vectors
- [x] 2.2 Implement search by words, by meaning and combined, for whole lessons and single rules; verify with a question whose lesson is obvious and with one that needs several
- [x] 2.3 Run all searches on the first set; choose by the rule in the specification and list the questions that failed

## 3. Answers

- [x] 3.1 Connect the answering model with structured answers and the engine as a tool; verify with the five questions of the owner
- [x] 3.2 Run `gemma4:26b` in the four situations, each within 5 minutes; verify that the runs are complete or marked as stopped
- [x] 3.3 Review the unmatched answers, record the reasons and score again
- [x] 3.4 If a limit is missed, improve the instructions once, then try the two other models; the improved instructions met all limits, so no other model was tried
- [x] 3.5 Run the chosen approach once on the second set

## 4. Decision

- [x] 4.1 Collect the blind ratings of the owner and judge separately whether the sample is true
- [x] 4.2 Write the results and the decision in `docs/technical-decisions`, with index and log; verify with the OKF validator and the link check
- [x] 4.3 Run the full build with Ollama unreachable

## Workflow follow-up

- Archive the change when the owner agrees, then propose the page where learners ask questions, if the results allow it.
