package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.util.Objects;

/**
 * A Spanish sentence with a blank for a verb form.
 *
 * @param before       the text before the blank, possibly empty
 * @param after        the text after the blank, starting with its own space when it needs one
 * @param romanian     the translation of the whole sentence, including the verb
 * @param namesSubject whether the sentence says who the subject is, so the pronoun is not needed
 */
public record Sentence(String verb, Tense tense, Person person, String before, String after, String romanian,
                       boolean namesSubject) {
    public Sentence {
        Objects.requireNonNull(verb);
        Objects.requireNonNull(tense);
        Objects.requireNonNull(person);
        Objects.requireNonNull(before);
        Objects.requireNonNull(after);
        Objects.requireNonNull(romanian);
    }
}
