package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.ConjugatedForm;
import dev.hablandoespanol.conjugation.FormVariant;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.conjugation.VariantKind;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Mutable working table of all forms of a verb while it is being conjugated.
 */
public final class FormTable {

    private final Map<Tense, Map<Person, List<FormVariant>>> forms = new EnumMap<>(Tense.class);
    private String gerund;
    private String participle;

    public FormTable() {
        for (Tense tense : Tense.values()) {
            var byPerson = new EnumMap<Person, List<FormVariant>>(Person.class);
            for (Person person : Person.values()) {
                byPerson.put(person, List.of());
            }
            forms.put(tense, byPerson);
        }
    }

    public void set(Tense tense, Person person, String text) {
        forms.get(tense).put(person, List.of(new FormVariant(text, VariantKind.STANDARD)));
    }

    public void set(Tense tense, Person person, List<FormVariant> variants) {
        forms.get(tense).put(person, List.copyOf(variants));
    }

    public void none(Tense tense, Person person) {
        forms.get(tense).put(person, List.of());
    }

    public List<FormVariant> get(Tense tense, Person person) {
        return forms.get(tense).get(person);
    }

    /** The main spelling of a form. */
    public String text(Tense tense, Person person) {
        List<FormVariant> variants = get(tense, person);
        if (variants.isEmpty()) {
            throw new IllegalStateException("No " + tense + " form for " + person);
        }
        return variants.getFirst().text();
    }

    /** Replaces the text of every variant of every form. */
    public void mapAll(UnaryOperator<String> operator) {
        for (Tense tense : Tense.values()) {
            for (Person person : Person.values()) {
                mapForm(tense, person, operator);
            }
        }
        gerund = operator.apply(gerund);
        participle = operator.apply(participle);
    }

    public void mapForm(Tense tense, Person person, UnaryOperator<String> operator) {
        List<FormVariant> mapped = new ArrayList<>();
        for (FormVariant v : get(tense, person)) {
            mapped.add(new FormVariant(operator.apply(v.text()), v.kind()));
        }
        set(tense, person, mapped);
    }

    public String gerund() {
        return gerund;
    }

    public void gerund(String gerund) {
        this.gerund = gerund;
    }

    public String participle() {
        return participle;
    }

    public void participle(String participle) {
        this.participle = participle;
    }

    public Map<Tense, Map<Person, ConjugatedForm>> toForms() {
        Map<Tense, Map<Person, ConjugatedForm>> result = new EnumMap<>(Tense.class);
        for (Tense tense : Tense.values()) {
            Map<Person, ConjugatedForm> byPerson = new EnumMap<>(Person.class);
            for (Person person : Person.values()) {
                byPerson.put(person, new ConjugatedForm(tense, person, get(tense, person)));
            }
            result.put(tense, byPerson);
        }
        return result;
    }

    public FormTable copy() {
        FormTable copy = new FormTable();
        for (Tense tense : Tense.values()) {
            for (Person person : Person.values()) {
                copy.set(tense, person, get(tense, person));
            }
        }
        copy.gerund = gerund;
        copy.participle = participle;
        return copy;
    }
}
