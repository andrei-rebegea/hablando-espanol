package dev.hablandoespanol.conjugation.reference;

import dev.hablandoespanol.conjugation.ConjugatedForm;
import dev.hablandoespanol.conjugation.FormVariant;
import dev.hablandoespanol.conjugation.Paradigm;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Flattens a paradigm into the same slots as {@link JehleReference}.
 */
final class EngineForms {

    private EngineForms() {
    }

    static Map<String, String> of(Paradigm paradigm) {
        Map<String, String> forms = new LinkedHashMap<>();
        for (Tense tense : Tense.values()) {
            for (Person person : Person.values()) {
                ConjugatedForm form = paradigm.form(tense, person);
                for (FormVariant variant : form.variants()) {
                    forms.put(JehleReference.slot(tense, person, variant.kind()), variant.text());
                }
            }
        }
        forms.put("GERUND", paradigm.gerund());
        forms.put("PARTICIPLE", paradigm.participle());
        return forms;
    }
}
