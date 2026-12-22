package dev.hablandoespanol.progress;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.drills.Outcome;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

/** One recorded drill answer. Kept for statistics now and for spaced repetition and the notebook later. */
@Table("drill_answer")
public record RecordedAnswer(@Id Long id, long profileId, String lessonId, int itemNumber, String verb, Tense tense,
                             Person person, String answer, Outcome outcome, String expected, Instant answeredAt) {

    public RecordedAnswer withId(Long id) {
        return new RecordedAnswer(id, profileId, lessonId, itemNumber, verb, tense, person, answer, outcome, expected, answeredAt);
    }
}
