# verb-conjugation Specification

## Purpose

Provides deterministic, trustworthy conjugation of Spanish verbs (Castilian norm, current RAE orthography) for every tense, mood and person needed up to DELE B2, so the rest of the application can generate and check verb forms without relying on an LLM.

## Requirements

### Requirement: Full paradigm for a verb
Given a Spanish infinitive, the system SHALL return its complete paradigm: every supported tense and mood for all six persons, the affirmative and negative imperative, and the infinitive, gerund and past participle. Supported tenses are the nine indicative tenses, the four subjunctive tenses and the imperative listed in the proposal.

#### Scenario: Paradigm of a regular -ar verb
- **WHEN** the paradigm of `hablar` is requested
- **THEN** the result contains a form for each supported tense and person
- **AND** the presente de indicativo forms are `hablo`, `hablas`, `habla`, `hablamos`, `habláis`, `hablan`
- **AND** the gerund is `hablando` and the past participle is `hablado`

#### Scenario: Single form lookup
- **WHEN** the form of `comer` for pretérito indefinido, person `vosotros`, is requested
- **THEN** the result is `comisteis`

### Requirement: Vosotros forms are always produced
The system SHALL produce `vosotros` forms in every tense and in the imperative. The system SHALL NOT hide or omit them; filtering forms for learners who do not study the Castilian variety is the caller's responsibility.

#### Scenario: Vosotros present
- **WHEN** the presente de indicativo of `vivir` is requested for `vosotros`
- **THEN** the result is `vivís`

#### Scenario: Vosotros present subjunctive
- **WHEN** the presente de subjuntivo of `hablar` is requested for `vosotros`
- **THEN** the result is `habléis`

### Requirement: Regular conjugation
The system SHALL conjugate regular `-ar`, `-er` and `-ir` verbs according to the standard endings for each tense, mood and person.

#### Scenario: Regular -er imperfect
- **WHEN** the pretérito imperfecto de indicativo of `comer` is requested
- **THEN** the forms are `comía`, `comías`, `comía`, `comíamos`, `comíais`, `comían`

#### Scenario: Regular -ir future
- **WHEN** the futuro simple of `vivir` is requested
- **THEN** the forms are `viviré`, `vivirás`, `vivirá`, `viviremos`, `viviréis`, `vivirán`

### Requirement: Stem-changing verbs
The system SHALL apply stem vowel changes (`e>ie`, `o>ue`, `e>i`, `u>ue`, `i>ie`) in the stressed forms where they occur, and the `e>i` / `o>u` changes of `-ir` verbs in the third-person preterite, the subjunctive and the gerund.

#### Scenario: e>ie in the present
- **WHEN** the presente de indicativo of `pensar` is requested
- **THEN** the forms are `pienso`, `piensas`, `piensa`, `pensamos`, `pensáis`, `piensan`

#### Scenario: o>ue and o>u in dormir
- **WHEN** the paradigm of `dormir` is requested
- **THEN** the presente de indicativo for `yo` is `duermo` and for `nosotros` is `dormimos`
- **AND** the pretérito indefinido for `él/ella/usted` is `durmió`
- **AND** the gerund is `durmiendo`

#### Scenario: u>ue in jugar
- **WHEN** the presente de indicativo of `jugar` is requested for `yo`
- **THEN** the result is `juego`

### Requirement: Spelling-change verbs
The system SHALL apply the spelling changes needed to keep a stem's pronunciation (`c>qu`, `g>gu`, `z>c`, `g>j`, `gu>gü`, `gu>g`, `c>z`) and the unstressed `i>y` between vowels.

#### Scenario: Preterite spelling changes
- **WHEN** the pretérito indefinido for `yo` is requested for `buscar`, `llegar`, `empezar` and `averiguar`
- **THEN** the results are `busqué`, `llegué`, `empecé` and `averigüé`

#### Scenario: Present spelling changes
- **WHEN** the presente de indicativo for `yo` is requested for `coger` and `seguir`
- **THEN** the results are `cojo` and `sigo`

#### Scenario: i>y between vowels
- **WHEN** the pretérito indefinido of `leer` is requested for `él/ella/usted` and `ellos/ellas/ustedes`
- **THEN** the results are `leyó` and `leyeron`

### Requirement: Accent-shifting verbs
The system SHALL place a written accent on the stem `i` or `u` of verbs that break a diphthong in their stressed forms (e.g. `enviar`, `actuar`, `reunir`, `prohibir`).

#### Scenario: Accented stem vowel
- **WHEN** the presente de indicativo for `yo` is requested for `enviar`, `actuar` and `reunir`
- **THEN** the results are `envío`, `actúo` and `reúno`
- **AND** the `nosotros` form of `enviar` is `enviamos`

### Requirement: Irregular first-person present
The system SHALL produce irregular `yo` forms of the present indicative (`-go`, `-zco`, and other irregular forms) and carry the irregular stem into the whole present subjunctive.

#### Scenario: -go and -zco verbs
- **WHEN** the presente de indicativo for `yo` is requested for `tener`, `salir` and `conocer`
- **THEN** the results are `tengo`, `salgo` and `conozco`

#### Scenario: Irregular stem in the subjunctive
- **WHEN** the presente de subjuntivo of `conocer` is requested for `vosotros`
- **THEN** the result is `conozcáis`

### Requirement: Strong preterites
The system SHALL produce irregular (strong) preterite stems with their unstressed endings, and carry the preterite stem into the imperfect subjunctive.

#### Scenario: Strong preterite with vosotros
- **WHEN** the pretérito indefinido of `tener` is requested
- **THEN** the forms are `tuve`, `tuviste`, `tuvo`, `tuvimos`, `tuvisteis`, `tuvieron`

#### Scenario: j-stem preterite
- **WHEN** the pretérito indefinido of `decir` is requested for `ellos/ellas/ustedes`
- **THEN** the result is `dijeron`

### Requirement: Irregular future and conditional stems
The system SHALL use the irregular future stem of a verb for both the futuro simple and the condicional simple.

#### Scenario: Irregular future and conditional
- **WHEN** the futuro simple of `tener` for `yo` and the condicional simple of `hacer` for `vosotros` are requested
- **THEN** the results are `tendré` and `haríais`

### Requirement: Compound tenses
The system SHALL build compound tenses from the matching form of `haber` followed by the past participle, using irregular participles where they exist.

#### Scenario: Pretérito perfecto with an irregular participle
- **WHEN** the pretérito perfecto compuesto of `hacer` is requested for `vosotros`
- **THEN** the result is `habéis hecho`

#### Scenario: Pluscuamperfecto de subjuntivo
- **WHEN** the pretérito pluscuamperfecto de subjuntivo of `escribir` is requested for `yo`
- **THEN** the result includes `hubiera escrito`

### Requirement: Both imperfect subjunctive forms
The system SHALL produce both the `-ra` and the `-se` form of the pretérito imperfecto de subjuntivo and of the pluscuamperfecto de subjuntivo, and identify which is which.

#### Scenario: -ra and -se forms
- **WHEN** the pretérito imperfecto de subjuntivo of `hablar` is requested for `vosotros`
- **THEN** the result contains `hablarais` as the `-ra` form and `hablaseis` as the `-se` form

### Requirement: Fully irregular verbs
The system SHALL produce the correct forms of fully irregular verbs, including at least `ser`, `ir`, `estar`, `haber`, `dar`, `ver`, `saber`, `caber` and `poder`.

#### Scenario: ser and ir share preterite forms
- **WHEN** the pretérito indefinido for `vosotros` is requested for `ser` and for `ir`
- **THEN** both results are `fuisteis`

#### Scenario: Irregular present of ir
- **WHEN** the presente de indicativo of `ir` is requested
- **THEN** the forms are `voy`, `vas`, `va`, `vamos`, `vais`, `van`

### Requirement: Imperative forms
The system SHALL produce the affirmative imperative for `tú`, `usted`, `nosotros`, `vosotros` and `ustedes`, and the negative imperative for the same persons. The system SHALL NOT produce an imperative for `yo`.

#### Scenario: Regular imperative with vosotros
- **WHEN** the imperative of `hablar` is requested for `vosotros`
- **THEN** the affirmative form is `hablad` and the negative form is `no habléis`

#### Scenario: Irregular tú imperatives
- **WHEN** the affirmative imperative for `tú` is requested for `tener`, `hacer`, `decir`, `ir`, `salir`, `poner`, `venir` and `ser`
- **THEN** the results are `ten`, `haz`, `di`, `ve`, `sal`, `pon`, `ven` and `sé`

#### Scenario: No imperative for yo
- **WHEN** the imperative of any verb is requested for `yo`
- **THEN** the system reports that the form does not exist instead of returning a form

### Requirement: Pronominal verbs
The system SHALL conjugate pronominal (reflexive) verbs such as `levantarse` with the matching reflexive pronoun before conjugated forms, including compound tenses and the negative imperative.

#### Scenario: Pronoun before the verb
- **WHEN** the presente de indicativo of `levantarse` is requested for `yo` and `vosotros`
- **THEN** the results are `me levanto` and `os levantáis`

#### Scenario: Pronoun in compound tense and negative imperative
- **WHEN** the pretérito perfecto compuesto of `levantarse` for `yo` and the negative imperative for `tú` are requested
- **THEN** the results are `me he levantado` and `no te levantes`

### Requirement: Enclitic pronouns
The system SHALL attach the reflexive pronoun to the affirmative imperative and the gerund, adding a written accent where the stress rules require it, dropping the final `-s` of the `nosotros` form before `nos` and the final `-d` of the `vosotros` form before `os`, with `idos` as the only exception.

#### Scenario: Accent added by an enclitic
- **WHEN** the affirmative imperative of `levantarse` for `tú` and its gerund are requested
- **THEN** the results are `levántate` and `levantándose`

#### Scenario: Dropped consonants
- **WHEN** the affirmative imperative of `sentarse` for `vosotros` and for `nosotros` is requested
- **THEN** the results are `sentaos` and `sentémonos`

#### Scenario: idos exception
- **WHEN** the affirmative imperative of `irse` is requested for `vosotros`
- **THEN** the result is `idos`

### Requirement: Current RAE orthography
The system SHALL write forms according to the 2010 RAE orthography: monosyllabic forms that contain a diphthong for orthographic purposes carry no written accent.

#### Scenario: Monosyllabic preterites without accent
- **WHEN** the pretérito indefinido of `reír` for `él/ella/usted` and of `fiar` for `yo` are requested
- **THEN** the results are `rio` and `fie`

### Requirement: Input validation and unknown verbs
The system SHALL reject input that is not a Spanish infinitive ending in `-ar`, `-er`, `-ir` (or `-arse`, `-erse`, `-irse`, or `-ír`) with a clear error. A well-formed infinitive that the system has no irregularity data for SHALL be conjugated as a regular verb and marked as not in the verb catalog.

#### Scenario: Invalid input
- **WHEN** the paradigm of `casa` is requested
- **THEN** the system returns an error stating that `casa` is not an infinitive

#### Scenario: Unknown but well-formed verb
- **WHEN** the paradigm of a well-formed infinitive that is not in the catalog is requested
- **THEN** the system returns its regular paradigm
- **AND** the result is marked as not in the verb catalog

### Requirement: Agreement with the reference dataset
For every verb in the reference verb database used for validation, the system's forms SHALL match the reference forms for every tense and person the system supports, except for differences recorded in a reviewed list of known discrepancies, each with a stated reason.

#### Scenario: Full reference check
- **WHEN** the automated validation runs against the reference database
- **THEN** every compared form matches the reference or appears in the known-discrepancies list

#### Scenario: Stale discrepancy
- **WHEN** a form listed as a known discrepancy now matches the reference
- **THEN** the validation fails and reports the entry as stale so it can be removed

### Requirement: Recognising a written form
The system SHALL find every verb of the catalog, tense and person that a written form can stand for, ignoring letter case. A form that belongs to no verb of the catalog SHALL give an empty result.

#### Scenario: One form, two tenses
- **WHEN** the form "hablamos" is looked up
- **THEN** the result contains the present indicative and the preterite of "hablar", first person plural

#### Scenario: Two verbs
- **WHEN** the form "fui" is looked up
- **THEN** the result contains both "ser" and "ir"

#### Scenario: Compound form
- **WHEN** the form "he escrito" is looked up
- **THEN** the result contains the present perfect of "escribir", first person singular

### Requirement: Recognising regularised forms
The system SHALL recognise a form that would be right if an irregular verb of the catalog were regular, and give the right form. A word that is a real form of any verb of the catalog, or a listed Spanish word, SHALL NOT be recognised as such a mistake.

#### Scenario: Irregular preterite made regular
- **WHEN** the word "dormieron" is checked
- **THEN** the result names "dormir", preterite, third person plural, and the right form "durmieron"

#### Scenario: Real word that looks like a mistake
- **WHEN** the noun "jugo" is checked
- **THEN** it is not reported, although "jugar" would give it if it were regular
