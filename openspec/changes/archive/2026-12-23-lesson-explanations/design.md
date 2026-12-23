# Design

## Context

Lessons are defined in `curriculum/a2-b1.yaml`, and their links open the drill directly. Requirements are in the delta specs of this change.

## Decisions

- **Separate content file.** Explanations live in `curriculum/explanations.yaml`, keyed by lesson id, so the lesson skeleton stays readable. Romanian prose is lesson content, like the lesson titles, so it is not in `messages.properties`.
- **Conjugation tables come from the engine.** The file only names the verbs. The table has one column per verb and one row per person of the lesson, for each tense of the lesson. The part after the infinitive's stem is highlighted; a form that does not keep the stem is highlighted whole, which makes irregular forms stand out. In compound tenses the form of `haber` is highlighted.
- **Examples are checked against the engine.** The verb form in an example is marked with asterisks and must be a form of one of the lesson's verbs in one of its tenses. A typo fails the build.
- **Vosotros content is separate.** Rules must not mention `vosotros`; a dedicated `vosotros` note does. The note, the table row and examples with a `vosotros` form are left out when the Castilian option is off.
- **Explanation page before the drill**, rather than a header above the items: the answer field takes the focus, which would scroll past a header. On the drill page the explanation is a closed `<details>` element, outside the block that htmx replaces.

## Risks / Trade-offs

- [The learner can look at the rules during the drill] → Intended for practice. Final tests will not include the explanation.
- [Prose rules cannot be checked automatically] → Tables and examples are; the rules are kept short.
