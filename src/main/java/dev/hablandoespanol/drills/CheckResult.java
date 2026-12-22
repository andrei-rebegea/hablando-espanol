package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.io.Serializable;
import java.util.Objects;

/**
 * The result of checking one answer.
 *
 * @param answer         the answer as given
 * @param outcome        the classification
 * @param expected       the expected form (its first variant)
 * @param otherTense     for {@link Outcome#OTHER_FORM}: the tense of the form given, otherwise {@code null}
 * @param otherPerson    for {@link Outcome#OTHER_FORM}: the person of the form given, otherwise {@code null}
 * @param missingPronoun for a pronominal verb answered without its pronoun: the pronoun, otherwise {@code null}
 */
public record CheckResult(String answer, Outcome outcome, String expected, Tense otherTense, Person otherPerson,
                          String missingPronoun) implements Serializable {
    public CheckResult {
        Objects.requireNonNull(answer);
        Objects.requireNonNull(outcome);
        Objects.requireNonNull(expected);
    }

    public boolean isCorrect() {
        return outcome == Outcome.CORRECT;
    }
}
