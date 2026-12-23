package dev.hablandoespanol.review;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

/** A verb whose latest answer, for a lesson, tense and person, was missed. */
public record TroubleVerb(String lessonId, String verb, Tense tense, Person person, int missed, int answers) {
}
