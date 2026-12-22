# Design

## Context

The repository is empty apart from the OpenSpec setup. This change creates the project skeleton and its first module. Requirements are in `specs/verb-conjugation/spec.md`; motivation and scope are in `proposal.md`.

Constraints:
- Java 25, Maven (both installed locally).
- The application will be a Spring Modulith application (later modules: curriculum, tutor, notebook, voice, MCP), so module boundaries must be set up now.
- The reference database (Fred Jehle, CC BY-NC-SA 3.0) may be used for testing, but production code and data should not be a derivative of it.

## Goals / Non-Goals

**Goals:**
- A conjugation engine whose core is plain Java, fast, side-effect free, and testable without Spring.
- Irregularity described as data (a verb catalog) plus a small number of rule classes, so adding a verb rarely needs new code.
- An automated check against the reference database that fails loudly on any unexplained difference.

**Non-Goals:**
- Reverse lookup (form → verb, tense, person) for checking learner answers. Useful later for the tutor, but a separate change.
- Accent-insensitive or typo-tolerant matching of learner input.
- Persistence, REST endpoints, UI.

## Decisions

### Project layout: one Maven module, Spring Modulith packages
A single Maven project with base package `dev.hablandoespanol`. Each application module is a direct sub-package (`dev.hablandoespanol.conjugation`, later `...curriculum`, `...tutor`). The module's public API lives in the module's root package; everything else lives in `...conjugation.internal`. A Spring Modulith `ApplicationModules.verify()` test enforces the boundaries from day one.

Alternative considered: a multi-module Maven build (one Maven module per feature). Rejected for now: more build boilerplate, and the user prefers to start in one project and separate later. Modulith keeps that later split cheap.

Versions: latest stable Spring Boot 4.x and the matching Spring Modulith at implementation time.

### Public API
A small immutable API in the module's root package:
- `Person` (six values), `Mood` and `Tense` enums covering exactly the forms in the spec. Imperative is modelled as its own tense with an affirmative/negative polarity.
- `ConjugationEngine` with `paradigm(String infinitive)` and `form(String infinitive, Tense tense, Person person)`.
- `Paradigm` and `ConjugatedForm` records. A `ConjugatedForm` can hold more than one variant (the `-ra` and `-se` subjunctive forms), each tagged. A missing form (imperative `yo`) is represented explicitly, not as `null` or an empty string.
- `Paradigm.inCatalog()` tells callers whether the verb came from the catalog or was conjugated as regular by default.
- Invalid input throws a dedicated `InvalidInfinitiveException`.

The engine is a plain class. A Spring `@Configuration` in the module exposes it as a bean for other modules; the engine itself has no Spring imports.

### Generation pipeline
Each form is built in fixed steps, so every irregularity class plugs into one step:

```
infinitive --> parse (stem, conjugation group, pronominal?)
           --> stem selection   (stem changes, -go/-zco, strong preterite,
                                 irregular future stem, accent shift)
           --> ending           (regular ending table per group/tense/person)
           --> orthography      (c>qu, g>j, z>c, gu>gü, i>y, ...)
           --> accentuation     (written accent from syllabification + stress rules)
           --> overrides        (catalog forms for fully irregular verbs)
           --> pronoun handling (proclitic, or enclitic + re-accentuation)
```

Compound tenses are composed: the `haber` form from the same engine plus the participle. Imperatives are derived: `tú` affirmative from the present indicative (or a catalog override), `vosotros` affirmative from the infinitive (`-r` → `-d`), all other imperative forms from the present subjunctive.

Alternative considered: storing every form of every verb in a table. Rejected: it cannot conjugate verbs outside the table, hides the rules that are the point of the module, and would in practice mean copying the reference data.

### Accentuation as a separate component
A syllabifier and stress-rule component decides written accents from the final spelling instead of hardcoding accents in endings. It is needed anyway for enclitic pronouns (`levántate`, `levantándose`) and makes the 2010 monosyllable rule (`rio`, `fie`) fall out of the rules instead of special cases. Endings keep their accents where the accent is part of the ending (`-é`, `-ó`, `-ía`), and the component validates the result.

### Verb catalog as our own data file
A catalog in `src/main/resources/conjugation/verbs.yaml` lists verbs with their irregularity classes (e.g. `stem: e>ie`, `yo: -go`, `preterite: tuv-`, `future: tendr-`, `participle: hecho`) and, only for fully irregular verbs, explicit form overrides. We write it ourselves from general grammar knowledge. Facts of the language are not owned by the reference database, but we do not copy its files into production resources.

The catalog starts with every irregular verb that appears in the reference database, so the validation can pass, plus common B2 verbs that are missing from it. It is loaded once and is immutable.

Alternative considered: hardcoding irregular verbs in Java. Rejected: harder to review, and later changes (curriculum, frequency lists) will want to attach metadata to the same verb list.

### Reference validation in tests
- The improved JSON version of the Jehle database (`miko3k/verbos`) is downloaded locally into `src/test/resources/reference/jehle/` by `scripts/fetch-reference-data.sh`. It is git-ignored: no third-party copyrighted file is committed. Attribution is in the README, and the reference test is skipped when the data is absent.
- A mapping layer translates the reference's tense names and persons to ours and ignores tenses we do not support (pretérito anterior, future subjunctive).
- A JUnit 5 parameterized test compares every verb, tense and person.
- `src/test/resources/reference/known-discrepancies.yaml` lists accepted differences, each with a reason (`pre-2010 orthography`, `reference error`, ...). The test fails on any unlisted mismatch, and also on any listed entry that now matches (stale).
- Spec scenarios are also written as plain JUnit tests, independent of the reference, so the spec is checked even if the reference data is replaced.

## Risks / Trade-offs

- [The reference uses pre-2010 accent rules or contains errors] → Discrepancies are listed one by one with a reason and reviewed by the user, never accepted in bulk. The stale check keeps the list honest.
- [Syllabification and stress edge cases (hiatus vs. diphthong, `uir` verbs like `huir`, `construir`)] → Dedicated unit tests for the accentuation component, written before the pipeline uses it.
- [Pronominal verbs and enclitics are probably not covered by the reference] → Covered by spec scenario tests and an extra hand-written table of pronominal forms.
- [Catalog completeness: a missing irregular verb is silently conjugated as regular] → `inCatalog()` makes this visible to callers, and later modules can choose to use only catalog verbs in exercises.
- [The CC BY-NC-SA license of the test data] → Kept only under test resources, with attribution. If the project ever becomes commercial, replace the oracle (e.g. Wiktionary-derived data under CC BY-SA). The tests are written against the mapping layer, so the swap is local.

## Migration Plan

Not applicable: first code in the repository, nothing to migrate or roll back.

## Open Questions

- Defective and impersonal verbs (`llover`, `soler`, `abolir`) get a full paradigm for now. Whether to mark forms that do not exist in practice can be decided when the curriculum needs it.
