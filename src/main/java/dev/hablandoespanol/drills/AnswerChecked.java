package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.time.Instant;

/** Published after each checked drill answer. Later consumers: progress, notebook, spaced repetition. */
public record AnswerChecked(long profileId, String lessonId, int itemNumber, String verb, Tense tense,
                            Person person, String answer, Outcome outcome, String expected, Instant answeredAt) {
}
