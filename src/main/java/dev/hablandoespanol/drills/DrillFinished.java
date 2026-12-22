package dev.hablandoespanol.drills;

import java.time.Instant;

/** Published when every item of a drill has an answer: the lesson counts as finished for the profile. */
public record DrillFinished(long profileId, String lessonId, Instant startedAt, Instant finishedAt, int correct,
                            int accentOnly, int otherForm, int wrong) {

    public int total() {
        return correct + accentOnly + otherForm + wrong;
    }
}
