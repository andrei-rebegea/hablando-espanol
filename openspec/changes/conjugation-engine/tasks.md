# Tasks

## 1. Project skeleton

- [x] 1.1 Create the Maven project (Java 25, latest stable Spring Boot 4.x, Spring Modulith, JUnit 5) with base package `dev.hablandoespanol` and an application class; verify `mvn verify` succeeds on the empty project
- [x] 1.2 Add a Spring Modulith `ApplicationModules.verify()` test and an empty `conjugation` module (root package plus `internal`); verify the test passes
- [x] 1.3 Add a `README.md` (project purpose, how to build and test, language conventions: code and docs in English, learner content in Romanian) and a `.gitignore`; verify the README's build command runs as written

## 2. Public API and verb parsing

- [x] 2.1 Define the public API types (`Person`, `Mood`, `Tense` incl. imperative polarity, `Paradigm`, `ConjugatedForm` with tagged variants and explicit "no form", `InvalidInfinitiveException`); verify they compile and that `internal` types are not exposed (Modulith test)
- [x] 2.2 Implement infinitive parsing (stem, `-ar`/`-er`/`-ir`/`-ír` group, pronominal `-se` suffix) and input validation; verify with unit tests incl. the "Invalid input" spec scenario

## 3. Accentuation component

- [x] 3.1 Implement syllabification (diphthongs, triphthongs, hiatus, `qu`/`gu` digraphs) and verify with unit tests covering hiatus words (`reír`, `oír`, `país`) and `-uir` verbs (`huir`, `construir`)
- [x] 3.2 Implement stress rules and written-accent placement, incl. the 2010 monosyllable rule; verify unit tests for `rio`, `fie`, `guion`, `levántate`, `levantándose`

## 4. Regular conjugation

- [x] 4.1 Implement ending tables for all supported simple tenses (indicative, subjunctive with `-ra`/`-se` variants) for the three groups; verify the "Regular conjugation", "Full paradigm" and "Both imperfect subjunctive forms" spec scenarios
- [x] 4.2 Implement the gerund and past participle; verify `hablando`/`hablado`, `comiendo`/`comido`, `viviendo`/`vivido`
- [x] 4.3 Implement compound tenses via `haber` + participle (with `haber` as a catalog verb); verify the "Compound tenses" spec scenarios once irregular participles exist (task 5.5)
- [x] 4.4 Implement imperatives (affirmative and negative, no `yo` form); verify the "Regular imperative with vosotros" and "No imperative for yo" scenarios and that `vosotros` forms are always present

## 5. Verb catalog and irregularity classes

- [x] 5.1 Define the `verbs.yaml` catalog format and an immutable loader; verify loading with a unit test and that unknown verbs produce a regular paradigm marked `inCatalog() == false`
- [x] 5.2 Implement stem-changing classes (`e>ie`, `o>ue`, `e>i`, `u>ue`, `i>ie`, incl. `-ir` preterite/gerund changes); verify the "Stem-changing verbs" spec scenarios
- [x] 5.3 Implement spelling-change rules (`c>qu`, `g>gu`, `z>c`, `g>j`, `gu>gü`, `gu>g`, `c>z`, `i>y`) and accent-shifting verbs; verify the "Spelling-change verbs" and "Accent-shifting verbs" spec scenarios
- [x] 5.4 Implement irregular `yo` present forms (`-go`, `-zco`, others) carried into the present subjunctive; verify the "Irregular first-person present" spec scenarios
- [x] 5.5 Implement strong preterites (carried into the imperfect subjunctive), irregular future/conditional stems and irregular participles; verify the "Strong preterites", "Irregular future and conditional stems" and "Compound tenses" spec scenarios
- [x] 5.6 Add fully irregular verbs as catalog overrides (`ser`, `ir`, `estar`, `haber`, `dar`, `ver`, `saber`, `caber`, `poder`, ...) and irregular `tú` imperatives; verify the "Fully irregular verbs" and "Irregular tú imperatives" spec scenarios

## 6. Pronominal verbs

- [x] 6.1 Implement proclitic reflexive pronouns for conjugated forms, compound tenses and the negative imperative; verify the "Pronoun before the verb" and "Pronoun in compound tense and negative imperative" spec scenarios
- [x] 6.2 Implement enclitic attachment for the affirmative imperative and gerund (re-accentuation, `-s`/`-d` dropping, `idos`); verify the "Enclitic pronouns" spec scenarios and a hand-written table of at least 10 pronominal verbs

## 7. Reference validation

- [x] 7.1 Add the `miko3k/verbos` JSON data under `src/test/resources/reference/jehle/` with its license and a `NOTICE` file giving attribution; verify the files are present and the source and license are stated in the README
- [x] 7.2 Implement the reference mapping (tense and person names, ignored tenses) and a parameterized test comparing every verb, tense and person; verify it runs and reports mismatches per form
- [x] 7.3 Add `known-discrepancies.yaml` support with a reason per entry and the stale-entry check; verify both the "Full reference check" and "Stale discrepancy" spec scenarios with test fixtures
- [x] 7.4 Fill the catalog with the irregular verbs found in the reference until only explained discrepancies remain; verify the full reference test passes and present the discrepancy list to the user for review

## 8. Integration

- [x] 8.1 Expose the engine as a Spring bean through a configuration class in the `conjugation` module; verify with a Spring Boot context test that the bean conjugates `ir` (`fuisteis`) and the Modulith verification still passes
- [x] 8.2 Run `mvn verify` and `openspec validate conjugation-engine --strict`; verify both succeed

## Workflow follow-up

- Archive the change with `/openspec-archive-change` after the user has reviewed the code and the discrepancy list.
