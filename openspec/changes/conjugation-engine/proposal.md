# Proposal

## Why

The app teaches Spanish (Castilian by default) to Romanian speakers with a focus on verbs in context, and every later feature (lessons, the LLM tutor, corrections, spaced repetition) needs a trustworthy source of truth for verb forms. A local LLM cannot be that source: it makes conjugation mistakes, especially with `vosotros` forms and irregular verbs. A deterministic, fully tested conjugation engine is the foundation the rest of the system checks against, and it has no dependencies, so it comes first.

## What Changes

- Bootstrap the project: a single Maven project (Java 25, Spring Boot, Spring Modulith) with the conjugation engine as its first module. The engine core is plain Java with no framework dependencies.
- Add a conjugation engine that produces the full paradigm of a Spanish verb for all six persons (`yo`, `tú`, `él/ella/usted`, `nosotros`, `vosotros`, `ellos/ellas/ustedes`), covering the tenses and moods needed up to DELE B2:
  - Indicative: presente, pretérito perfecto compuesto, pretérito indefinido, pretérito imperfecto, pretérito pluscuamperfecto, futuro simple, futuro compuesto, condicional simple, condicional compuesto.
  - Subjunctive: presente, pretérito imperfecto (both `-ra` and `-se` forms), pretérito perfecto, pretérito pluscuamperfecto.
  - Imperative: affirmative and negative, including the Castilian `vosotros` forms (`hablad`, `no habléis`).
  - Non-finite forms: infinitivo, gerundio, participio.
- Model irregularity as named, reusable classes rather than per-verb exceptions where possible: stem changes (`e>ie`, `o>ue`, `e>i`, `u>ue`), spelling changes (`c>qu`, `g>gu`, `z>c`, `g>j`, `gu>gü`, `i>y`), accent-shifting verbs that break a diphthong in stressed forms (`envío`, `actúo`, `reúno`, `prohíbo`), `-go` and `-zco` first-person forms, strong preterites (`tuve`, `hice`, `dije`), irregular future/conditional stems, irregular participles, and a small set of fully irregular verbs (`ser`, `ir`, `estar`, `haber`, ...).
- Support pronominal (reflexive) verbs: reflexive pronouns in conjugated forms (`me levanto`) and enclitic attachment with correct accents in the imperative and gerund (`levántate`, `levantándose`), including the Castilian `vosotros` imperative that drops the `-d` (`sentaos`, with the `idos` exception).
- Produce forms that follow current RAE orthography (2010 rules, e.g. `rio`, `guion`-style monosyllables without an accent mark).
- Always produce the complete paradigm, `vosotros` included. Hiding `vosotros` for learners who unchecked the Castilian option is the caller's concern, not the engine's.
- Validate the engine automatically against Fred Jehle's conjugated Spanish verb database (600+ verbs) as a test oracle, with a documented, reviewed list of known discrepancies (for example, forms written under pre-2010 accent rules).

Out of scope:
- Rarely used forms beyond B2: pretérito anterior and the future subjunctive.
- Regional variants other than Castilian (e.g. `voseo`).
- Choosing which verbs or tenses a learner studies, and generating sentences around them (later changes: curriculum and LLM tutor).
- Any LLM, database or web UI.

## Capabilities

### New Capabilities
- `verb-conjugation`: deterministic conjugation of Spanish verbs across all persons, tenses, moods and non-finite forms needed up to B2, including irregularity classes, pronominal verbs and Castilian `vosotros` forms, following current RAE orthography.

### Modified Capabilities
<!-- None: this is the first capability in the project. -->

## Impact

- New code: the Maven project skeleton and a `conjugation` module, the first module of the Spring Modulith application. Later modules (curriculum, tutor, notebook, voice, MCP) will call its public API.
- New test data: the Jehle verb database (or the improved JSON version, `miko3k/verbos`) stored as a test resource. Its license is CC BY-NC-SA 3.0: non-commercial use, attribution required, derivatives under the same license. This is fine for a personal and portfolio project. The repository must carry attribution and a NOTICE, and commercial use would need a different oracle (e.g. Wiktionary-derived data).
- Dependencies: JUnit 5 for tests. The engine itself adds no runtime dependencies.
