package dev.hablandoespanol.review.internal;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static dev.hablandoespanol.review.internal.Rating.AGAIN;
import static dev.hablandoespanol.review.internal.Rating.GOOD;
import static dev.hablandoespanol.review.internal.Rating.HARD;
import static org.assertj.core.api.Assertions.assertThat;

/** Expected values printed by the reference Python package (fsrs 6.3.4), without learning steps or fuzzing. */
class FsrsTest {

    private static final Offset<Double> PRECISION = Offset.offset(1e-6);

    private record Step(Rating rating, int daysLater, double stability, double difficulty, int interval) {
    }

    private static void check(Step... steps) {
        Memory memory = null;
        LocalDate day = LocalDate.of(2026, 1, 1);
        for (Step s : steps) {
            day = day.plusDays(s.daysLater());
            memory = Fsrs.review(memory, s.rating(), day);
            assertThat(memory.stability()).as("stability after %s", s).isEqualTo(s.stability(), PRECISION);
            assertThat(memory.difficulty()).as("difficulty after %s", s).isEqualTo(s.difficulty(), PRECISION);
            assertThat(ChronoUnit.DAYS.between(day, Fsrs.due(memory))).as("interval after %s", s)
                    .isEqualTo(s.interval());
        }
    }

    @Test
    void remembered() {
        check(new Step(GOOD, 0, 2.306500, 2.118104, 2), new Step(GOOD, 2, 10.964332, 2.111214, 11),
                new Step(GOOD, 11, 46.280217, 2.104331, 46), new Step(GOOD, 46, 162.862202, 2.097455, 163),
                new Step(GOOD, 163, 497.447194, 2.090586, 497));
    }

    @Test
    void forgotten() {
        check(new Step(AGAIN, 0, 0.212000, 6.413300, 1), new Step(GOOD, 0, 0.246689, 6.402115, 1),
                new Step(GOOD, 1, 2.021477, 6.390941, 2), new Step(HARD, 3, 5.534989, 7.589367, 6),
                new Step(AGAIN, 8, 1.030804, 9.192870, 1), new Step(GOOD, 1, 2.007859, 9.178905, 2));
    }

    @Test
    void severalAnswersOnOneDay() {
        check(new Step(HARD, 0, 1.293100, 5.112171, 1), new Step(HARD, 0, 1.293100, 6.740460, 1),
                new Step(AGAIN, 0, 0.451403, 8.913840, 1), new Step(GOOD, 5, 2.458453, 8.900154, 2));
    }

    @Test
    void retrievabilityFallsToTheTargetWithinTheStability() {
        LocalDate day = LocalDate.of(2026, 1, 1);
        Memory memory = Fsrs.review(null, GOOD, day);
        assertThat(Fsrs.retrievability(memory, day)).isEqualTo(1);
        assertThat(Fsrs.retrievability(memory, day.plusDays(2))).isEqualTo(0.909493, PRECISION);
    }
}
