package dev.hablandoespanol.conjugation;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * The complete conjugation of one verb.
 *
 * @param infinitive the infinitive as requested, e.g. {@code "levantarse"}
 * @param gerund     the gerund, with the enclitic pronoun for pronominal verbs ({@code "levantándose"})
 * @param participle the past participle ({@code "levantado"})
 * @param inCatalog  {@code true} if the verb is in the verb catalog; {@code false} if it was unknown and
 *                   conjugated as a regular verb
 * @param forms      every finite form, by tense and person
 */
public record Paradigm(String infinitive, String gerund, String participle, boolean inCatalog,
                       Map<Tense, Map<Person, ConjugatedForm>> forms) {

    public Paradigm {
        Objects.requireNonNull(infinitive, "infinitive");
        Objects.requireNonNull(gerund, "gerund");
        Objects.requireNonNull(participle, "participle");
        var copy = new EnumMap<Tense, Map<Person, ConjugatedForm>>(Tense.class);
        for (Tense tense : Tense.values()) {
            var byPerson = forms.get(tense);
            if (byPerson == null || byPerson.size() != Person.values().length) {
                throw new IllegalArgumentException("Missing forms for " + tense);
            }
            copy.put(tense, Map.copyOf(new EnumMap<>(byPerson)));
        }
        forms = Map.copyOf(copy);
    }

    /** The form for one tense and person. */
    public ConjugatedForm form(Tense tense, Person person) {
        return forms.get(tense).get(person);
    }
}
