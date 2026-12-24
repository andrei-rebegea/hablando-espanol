# Tasks

## 1. Tests on GitHub

- [ ] 1.1 Add the link check as a test over `README.md` and `docs/`; verify that it passes, and that it fails for a link to a missing file
- [ ] 1.2 Add `.github/workflows/build.yml` with pinned actions, read-only permissions and a time limit; verify with a workflow linter
- [ ] 1.3 Push and check the first run on GitHub; verify that it passes, that only the reference comparison and the benchmark are skipped, and note its duration

## 2. README

- [ ] 2.1 Move the developer details to `docs/development.md`; verify that every section of the old README is in one of the two files
- [ ] 2.2 Add a script that fills a temporary installation with an invented profile and takes the screenshots; verify size, readability and that no personal data is visible
- [ ] 2.3 Write the new README with badge, screenshots and captions; verify every number and claim against the code, the benchmark reports and the decision pages, and view it as rendered on GitHub
- [ ] 2.4 Have the owner read the README and approve the part about how the project was built

## 3. Documentation and publishing check

- [ ] 3.1 Add a page on the automated build to `docs/technical-decisions` and update the process page, index and log; verify with the OKF validator and the link check
- [ ] 3.2 Search the whole history again for private data, keys and third-party files; verify that nothing is found and give the owner the steps for publishing on GitHub

## Workflow follow-up

- The owner makes the repository public, and sets its description and topics.
- Archive the change.
