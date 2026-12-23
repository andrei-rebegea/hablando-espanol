package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.Sentence;

import java.io.Serializable;
import java.util.Objects;

/**
 * One item of a drill: conjugate {@code verb} in {@code tense} for {@code person}, in the blank of a sentence.
 *
 * @param number       1-based position in the drill
 * @param lessonId     the lesson the sentence comes from
 * @param before       the sentence before the blank
 * @param after        the sentence after the blank
 * @param romanian     the translation, shown after the answer
 * @param namesSubject whether the sentence names its subject, so the pronoun is not shown
 */
public record DrillItem(int number, String lessonId, String verb, Tense tense, Person person, String before,
                        String after, String romanian, boolean namesSubject) implements Serializable {
    public DrillItem {
        Objects.requireNonNull(lessonId);
        Objects.requireNonNull(verb);
        Objects.requireNonNull(tense);
        Objects.requireNonNull(person);
        Objects.requireNonNull(before);
        Objects.requireNonNull(after);
        Objects.requireNonNull(romanian);
    }

    public static DrillItem of(int number, String lessonId, Sentence s) {
        return new DrillItem(number, lessonId, s.verb(), s.tense(), s.person(), s.before(), s.after(),
                s.romanian(), s.namesSubject());
    }

    /** The subject pronoun shown to the learner, for example {@code vosotros}. */
    public String pronoun() {
        return person.label();
    }

    public String tenseName() {
        return tense.spanishName();
    }
}
