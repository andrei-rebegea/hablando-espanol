# Tasks

## 1. Explanations

- [x] 1.1 Add the explanation model, loader and startup validation to `curriculum`; verify the "Misspelled form in an example" scenario with a fixture
- [x] 1.2 Write `curriculum/explanations.yaml` for all A2 and B1 lessons; verify that the real file loads and the "Regular present tense" and "Castilian option off" scenarios

## 2. Pages

- [x] 2.1 Add the lesson page and link the lessons list to it; verify the "Opening a lesson" scenario with MockMvc
- [x] 2.2 Add the collapsed explanation to the drill page; verify the "Looking up the rule" scenario with MockMvc

## 3. Integration

- [x] 3.1 Update the README and run `mvn verify` and `openspec validate lesson-explanations --strict`; verify both succeed
