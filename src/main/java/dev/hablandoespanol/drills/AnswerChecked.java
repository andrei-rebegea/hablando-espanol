package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.time.Instant;

/** Published after each checked drill answer. {@code lessonId} is the lesson the item comes from, also in a review. */
public record AnswerChecked(long profileId, String lessonId, int itemNumber, String verb, Tense tense,
                            Person person, String answer, Outcome outcome, String expected, Instant answeredAt) {
}
