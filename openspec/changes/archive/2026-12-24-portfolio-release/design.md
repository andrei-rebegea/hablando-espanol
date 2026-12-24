# Design

## Context

- The build is `mvn verify` with Java 25. Database tests start `pgvector/pgvector:pg18` through Testcontainers.
- Tests need no Ollama: the last build passed with the model address unreachable. The benchmark runs only on request.
- `ReferenceAgreementTest` needs the Jehle data (CC BY-NC-SA), which is never committed. Without it the test is skipped.
- The user interface is in Romanian, while most visitors of the repository will read English.
- A search of all 35 commits on 2026-12-24 found no private address, key, home path or third-party data set.

## Goals / Non-Goals

**Goals:** a visitor understands the project from the first screen and can verify its claims; every claim in the README is true today.

**Non-Goals:** deployment, releases, code coverage, running a language model on GitHub.

## Decisions

**1. Short README, details in `docs/development.md`.** One long file serves neither reader. A separate portfolio page was rejected, because visitors open the README first.

Order: one-sentence summary and badge, screenshots, what it does, decisions worth reading, AI in the product, how it was built, what is planned, quick start, licence.

**2. AI is described in two separate parts.** *In the product:* a local model proposes corrections, code checks them, and the choice of model was measured. *In the making:* the owner sets goals, chooses and tests; Claude Code writes most of the code and texts. RAG and MCP are listed as planned. The numbers come with their limits: the test sentences were written by the AI assistant and not reviewed by a native speaker.

The owner approves the wording about their role before the repository becomes public.

**3. Screenshots from a temporary installation** with an invented profile, never the owner's data: drill, writing practice with real corrections, lesson explanation, progress. They are PNG files of at most 300 KB each, with English captions that explain the Romanian interface.

**4. One GitHub Actions job running `mvn verify`.** It uses an Ubuntu runner, which has Docker for Testcontainers, and Temurin 25. Splitting the tests over several jobs would use more minutes for a short build.

- Runs on pushes to `main`, on pull requests and by hand.
- Read-only permissions and no secrets. Actions are pinned to a commit, so a moved tag cannot change what runs.
- A newer push cancels the run in progress; a run stops after 15 minutes. Test reports are kept only for failed runs.

**5. The reference comparison stays local.** The project's rule is that the data is for local, personal use, so the workflow does not download it. The README says that this comparison is not part of the badge.

**6. The link check is a plain test** over `README.md` and `docs/`: relative links must point to existing files. External links are not checked, because a site that is down should not break the build.

## Risks / Trade-offs

- [The build passes here but fails on GitHub, for example with Docker instead of Podman] → the first runs happen while the repository is private.
- [Private repositories have a monthly limit of free minutes] → one job, cancelled when outdated; the duration of the first run is checked.
- [Screenshots become outdated] → few of them, made with a documented script that can be run again.
- [What becomes public cannot be taken back] → the history check is repeated right before the owner publishes.
