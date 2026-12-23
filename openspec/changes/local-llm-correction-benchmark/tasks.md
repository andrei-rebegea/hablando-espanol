# Tasks

## 1. Test set and scoring

- [x] 1.1 Write the 80 sentences with categories and accepted corrections; verify the "Incomplete entry" scenario and that the engine knows every verb form in the accepted corrections
- [x] 1.2 Implement scoring and the report; verify the "Correct sentence changed" and "Unlisted correction" scenarios and the limits with unit tests

## 2. Benchmark

- [x] 2.1 Connect to Ollama with Spring AI and structured answers; verify with `gemma4:e2b` on five sentences that valid answers come back, or switch to the HTTP API
- [x] 2.2 Make the benchmark run only on request and continue after an interruption; verify that the normal build passes with Ollama unreachable and that a stopped run continues

## 3. Models

- [x] 3.1 Update Ollama to 0.40.25 (the user runs the command); verify the version and that `gemma4:e2b` still answers
- [x] 3.2 Download the six models; verify each answers one sentence, and record its share on the graphics card

## 4. Results

- [x] 4.1 Run all models on all sentences; drop those over 5 minutes, add three candidates, tune the instructions and check the finalists on 40 new sentences; verify that every reported run is complete
- [x] 4.2 Review unlisted corrections, record the reasons and score again; verify that no answer is left unreviewed
- [x] 4.3 Collect the blind ratings of the Romanian explanations; verify that both models are rated
- [x] 4.4 Write the results and the decision in `docs/technical-decisions`, and update the page on using LLMs; verify the bundle with the OKF validator and run the full build
