# Tasks

## 1. Infrastructure

- [x] 1.1 Spike: check whether Spring Boot's Docker Compose support and Testcontainers work with rootless Podman on this machine (socket, `podman compose`, Ryuk); record the outcome and the chosen setup (or the `podman run` fallback) in the README, and verify by starting a `pgvector/pgvector` container from a throwaway test
- [x] 1.2 Add dependencies (Spring Web, Thymeleaf, Spring Data JDBC, Flyway, PostgreSQL driver, Spring Modulith JDBC event registry, htmx WebJar, Testcontainers) and the `compose.yaml` / datasource setup from 1.1; verify `mvn verify` passes and a Spring Boot context test starts against the database
- [x] 1.3 Add the shared web layout, `messages.properties` (Romanian), a `Clock` bean and an htmx-enabled base template in the `web` module; verify with a MockMvc test that a page renders its title from the localization file

## 2. DELE exam structure

- [x] 2.1 Implement the `dele` module model, YAML loader and startup validation (unique task ids, groups, points); verify with unit tests incl. the "Unknown task" scenario and a test that loads the real file
- [x] 2.2 Write `dele/dele-structure.yaml` for B1, B2 and C1 in our own words, with `source` and `verified` on every level, test and task; verify the "DELE B2 tests", "Tasks of the B2 reading test", "Looking up a task", "B2 groups" and "Listing unverified entries" scenarios
- [x] 2.3 Implement the pass rule per level; verify the "Pass" and "No compensation between groups" scenarios

## 3. Learner profiles

- [x] 3.1 Add the `profile` table (Flyway), aggregate and repository; verify with a Testcontainers repository test
- [x] 3.2 Implement profile creation, editing and deletion with validation and the `ProfileDeleted` event; verify the "Profile with defaults", "Target not above current level", "Target date in the past", "Duplicate name", "Raising the current level" and "Deleting one of two profiles" scenarios (deletion checked again with progress data in 6.1)
- [x] 3.3 Implement `CurrentProfile` (session-based) and the `web` interceptor; verify the "No profile chosen" and "Empty installation" scenarios with MockMvc
- [x] 3.4 Build the chooser, create, edit and delete-confirmation pages; verify the "Choosing a profile", "Switching profile" and "Chooser in Romanian" scenarios with MockMvc

## 4. Curriculum

- [ ] 4.1 Implement the `curriculum` module model, YAML loader and startup validation against the conjugation catalog and the DELE task ids; verify the "Unknown verb" and "Unknown DELE task" scenarios with test fixtures
- [ ] 4.2 Write `curriculum/a2-b1.yaml` (ordered A2 and B1 lessons following the Plan Curricular order, Romanian titles) and the tense cue table; verify the "Lesson sequence", "A lesson's tags", "Coverage check" and "Plural persons include vosotros" scenarios against the real file
- [ ] 4.3 Implement starting point, next lesson and level-completed logic as pure functions of a level and finished lesson ids; verify the "A2 learner", "B1 learner", "Level without content", "Next lesson after two finished" and "Repeating a past lesson" scenarios

## 5. Conjugation drills

- [ ] 5.1 Implement drill generation (items, cues, Castilian filter, seeded randomness); verify the "Items follow the lesson", "Castilian option off", "Castilian option on" and "Two attempts" scenarios
- [ ] 5.2 Implement answer checking with the four classifications and the missing-pronoun case; verify the "Correct answer", "Missing accent mark", "Another person of the same verb", "Both imperfect subjunctive forms", "Wrong answer" and "Missing reflexive pronoun" scenarios
- [ ] 5.3 Build the drill page (htmx answers, in-place feedback, final summary) with the attempt in the session, publishing `AnswerChecked` and `DrillFinished`; verify the "Drill summary" scenario with MockMvc and a Modulith event test

## 6. Learning progress

- [ ] 6.1 Add the session and answer tables (Flyway, `ON DELETE CASCADE`) and the event listeners; verify the "Lesson finished twice" and "Answer recorded" scenarios with Spring Modulith `Scenario` tests, and "Deleting one of two profiles" with progress data present
- [ ] 6.2 Implement the statistics (lessons per day, consistency, hour estimates, needed and recent pace, practice per DELE group) with an injected `Clock`; verify the "Average over 14 days", "Active days", "Hours needed from A2 to B2", "On track", "Behind", "New learner", "One group not practised" and "Separate statistics" scenarios
- [ ] 6.3 Build the profile statistics page and the lessons page in `web` (next lesson, all lessons, level-completed suggestion); verify the "All A2 lessons finished" scenario and that the lessons page suggests the next lesson, with MockMvc

## 7. Integration

- [ ] 7.1 Add an end-to-end MockMvc test against Testcontainers: create a profile, choose it, finish a lesson's drill, and see the session counted on the statistics page; verify it passes
- [ ] 7.2 Update the README (how to run the app with Podman, the modules, the content files and their sources) and verify the documented run command starts the app and serves the chooser page
- [ ] 7.3 Run `mvn verify` (including `ModularityTests`) and `openspec validate profile-and-curriculum --strict`; verify both succeed

## Workflow follow-up

- Archive the change with `/openspec-archive-change` after the user has tried the app.
