---
type: Technical Decision
title: "The build on GitHub"
description: "Every push runs the full build with read-only rights and pinned actions; what it cannot check is said openly."
tags: [ci, github-actions, testing, security]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-24T13:30:00Z" }
---

# The build on GitHub

## Challenge

"All tests pass" is a claim about one computer. A visitor of the repository should be able to see it confirmed on a clean machine, and a change that works only on the developer's computer should be noticed.

## Decision

One GitHub Actions job runs `mvn verify` for every push to `main` and every pull request. The README shows its result.

## How it works

- **The real database, again.** The runner has Docker, so Testcontainers starts the [same PostgreSQL image](real-database-tests.md) as the local build does with Podman.
- **No language model.** Tests use a stand-in for the model, and the [benchmark](../ai/local-model-benchmark.md) runs only on request. Its stored results are still checked in every build.
- **Few rights.** The job can only read the repository and uses no secrets. Actions are pinned to a commit, because a tag can be moved to other code.
- **Few minutes.** A newer push cancels the run in progress, and a run stops after 15 minutes.
- **Links are tested.** A unit test follows every relative link in the README and in `docs/`, so a moved file fails the build.

## What the badge does not cover

- **The comparison with the [reference database](reference-oracle.md).** Its licence allows non-commercial use, and the project keeps it for local, personal use, so the workflow does not download it. The test is skipped on GitHub.
- **The quality of the corrections.** That is measured by the benchmark, on a computer with the model.

## Alternatives rejected

- **Several parallel jobs.** The whole build takes about half a minute on the development computer and a minute and a half on GitHub, so starting more machines would cost more than it saves.
- **Downloading the reference data in the workflow.** It would make the badge stronger, but breaks the project's own rule on third-party material.
- **Checking external links.** A site that is down for an hour should not fail the build.

## Code

- [Workflow](../../../.github/workflows/build.yml), [DocumentationLinksTest](../../../src/test/java/dev/hablandoespanol/DocumentationLinksTest.java)
