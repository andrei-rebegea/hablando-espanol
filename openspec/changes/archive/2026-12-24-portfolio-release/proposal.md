# Proposal

## Why

The repository is meant to be linked from a CV, and the two things it was waiting for now exist: a feature that uses a language model, and measurements of it. But its README is written for developers who already know the project, and nothing shows a visitor that the tests pass.

## What Changes

- **A README for a visitor with two minutes:** what the application does, screenshots, the engineering decisions worth reading with links to their pages, how AI is used in the product and in building it, and how to run it.
- **Developer details move** to `docs/development.md`: requirements, build, configuration, modules, content files, conventions. Nothing is dropped.
- **Tests on GitHub:** the full build runs on every push to `main` and on pull requests, with a status badge in the README.
- **A link check in the build**, so that a moved file cannot leave a dead link in the README or the documentation.
- **A check before publishing:** the whole history is searched for private data and third-party material.

Out of scope: making the repository public (the owner does that on GitHub, after reading the README), a hosted demo, new features, an English user interface.

## Capabilities

### New Capabilities

None. The change adds documentation and build tooling; the application behaves as before, so `.openspec.yaml` sets `skip_specs: true`.

### Modified Capabilities

None.

## Impact

- `README.md`, new `docs/development.md` and `docs/images/`
- New `.github/workflows/build.yml`; uses GitHub Actions minutes while the repository is private
- One new test for links; no new dependency and no change in application code
- `docs/technical-decisions`: a page on the automated build, and the process page
