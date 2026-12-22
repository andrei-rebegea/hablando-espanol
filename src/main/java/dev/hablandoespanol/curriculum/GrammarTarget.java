package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.util.List;
import java.util.Objects;

/** A tense practised in a lesson, with the persons practised. */
public record GrammarTarget(Tense tense, List<Person> persons) {
    public GrammarTarget {
        Objects.requireNonNull(tense);
        persons = List.copyOf(persons);
    }
}
