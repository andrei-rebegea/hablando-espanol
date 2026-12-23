package dev.hablandoespanol.conjugation;

import java.util.Objects;

/** One reading of a written form: "hablamos" has two, the present and the preterite of hablar. */
public record RecognisedForm(String infinitive, Tense tense, Person person) {
    public RecognisedForm {
        Objects.requireNonNull(infinitive, "infinitive");
        Objects.requireNonNull(tense, "tense");
        Objects.requireNonNull(person, "person");
    }
}
