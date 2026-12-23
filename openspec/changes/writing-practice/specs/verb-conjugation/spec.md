# Spec Delta

## ADDED Requirements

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
