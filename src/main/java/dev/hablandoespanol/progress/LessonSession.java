package dev.hablandoespanol.progress;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

/** One finished lesson (a finished drill attempt). Finishing a lesson again is another session. */
@Table("lesson_session")
public record LessonSession(@Id Long id, long profileId, String lessonId, Instant startedAt, Instant finishedAt,
                            int correct, int accentOnly, int otherForm, int wrong) {

    public LessonSession withId(Long id) {
        return new LessonSession(id, profileId, lessonId, startedAt, finishedAt, correct, accentOnly, otherForm, wrong);
    }
}
