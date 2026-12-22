package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.io.Serializable;
import java.util.Objects;

/**
 * One item of a drill: conjugate {@code verb} in {@code tense} for {@code person}, introduced by {@code cue}.
 *
 * @param number 1-based position in the drill
 * @param cue    a Spanish time or context marker that fits the tense, for example {@code Ayer}
 */
public record DrillItem(int number, String verb, Tense tense, Person person, String cue) implements Serializable {
    public DrillItem {
        Objects.requireNonNull(verb);
        Objects.requireNonNull(tense);
        Objects.requireNonNull(person);
        Objects.requireNonNull(cue);
    }

    /** The subject pronoun shown to the learner, for example {@code vosotros}. */
    public String pronoun() {
        return person.label();
    }

    public String tenseName() {
        return tense.spanishName();
    }
}
