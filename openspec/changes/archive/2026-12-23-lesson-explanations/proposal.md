# Proposal

## Why

Trying the app showed that a lesson feels like a test: it opens directly with 15 items and never states the rule being practised. Learners need the rule and some examples first, then the practice.

## What Changes

- Every existing lesson (A2 and B1) gets an explanation in Romanian: short rules, a conjugation table and translated Spanish examples.
- Opening a lesson shows the explanation page, with a button that starts the drill.
- The drill keeps its current format. The explanation is available on the drill page, collapsed.
- Content about `vosotros` is hidden when the profile has the Castilian option off.

Out of scope: final tests before DELE. They will reuse the current drill format, without the explanation, in a later change.

## Capabilities

### New Capabilities
<!-- None. -->

### Modified Capabilities
- `curriculum`: every lesson has an explanation, checked at startup and shown when the lesson is opened.
- `conjugation-drills`: the drill page gives access to the lesson's explanation.

## Impact

- `curriculum` module: new content file `curriculum/explanations.yaml`, its loader and a small public API.
- `web`: new lesson page at `/lessons/{id}`; the lessons list links to it instead of the drill.
- `drills`: the drill page includes the collapsed explanation.
- No database changes. Depends on the `profile-and-curriculum` change, which must be archived first.
