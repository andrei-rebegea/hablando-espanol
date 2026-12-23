package dev.hablandoespanol.conjugation;

import java.util.Objects;

/**
 * An invented form that follows the regular pattern of an irregular verb, such as "dormieron".
 *
 * @param infinitive the irregular verb
 * @param tense      the tense, or {@code null} for a participle ("hacido")
 * @param person     the person, or {@code null} for a participle
 * @param right      the right form, such as "durmieron"
 */
public record RegularisedForm(String infinitive, Tense tense, Person person, String right) {
    public RegularisedForm {
        Objects.requireNonNull(infinitive, "infinitive");
        Objects.requireNonNull(right, "right");
    }
}
