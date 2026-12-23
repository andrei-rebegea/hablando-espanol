package dev.hablandoespanol.review.internal;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static java.lang.Math.exp;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.pow;

/**
 * The FSRS-6 memory model with its default parameters (Free Spaced Repetition Scheduler, by the
 * open-spaced-repetition project), counting whole days. Written from the published formulas.
 */
final class Fsrs {

    private static final double[] W = {0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666,
            0.796, 1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542};
    private static final double RETENTION = 0.9;
    private static final double DECAY = -W[20];
    private static final double FACTOR = pow(0.9, 1 / DECAY) - 1;
    private static final double MIN_STABILITY = 0.001;
    private static final int EASY = 4;

    private Fsrs() {
    }

    /** The state after an answer; {@code before} is {@code null} for the first one. */
    static Memory review(Memory before, Rating rating, LocalDate day) {
        if (before == null) {
            return new Memory(W[rating.grade - 1], clampDifficulty(initialDifficulty(rating.grade)), day);
        }
        double stability = day.isAfter(before.reviewed())
                ? laterDay(before, rating, retrievability(before, day))
                : sameDay(before.stability(), rating);
        return new Memory(max(stability, MIN_STABILITY), difficulty(before.difficulty(), rating), day);
    }

    /** The probability of remembering on {@code day}. */
    static double retrievability(Memory memory, LocalDate day) {
        long elapsed = max(0, ChronoUnit.DAYS.between(memory.reviewed(), day));
        return pow(1 + FACTOR * elapsed / memory.stability(), DECAY);
    }

    /** The day the probability of remembering falls to the target, at least one day after the last answer. */
    static LocalDate due(Memory memory) {
        double days = memory.stability() / FACTOR * (pow(RETENTION, 1 / DECAY) - 1);
        return memory.reviewed().plusDays(max(1, Math.round(days)));
    }

    private static double laterDay(Memory m, Rating rating, double r) {
        double s = m.stability();
        double d = m.difficulty();
        if (rating == Rating.AGAIN) {
            double forgotten = W[11] * pow(d, -W[12]) * (pow(s + 1, W[13]) - 1) * exp(W[14] * (1 - r));
            return min(forgotten, s / exp(W[17] * W[18]));
        }
        double hardPenalty = rating == Rating.HARD ? W[15] : 1;
        return s * (1 + exp(W[8]) * (11 - d) * pow(s, -W[9]) * (exp(W[10] * (1 - r)) - 1) * hardPenalty);
    }

    private static double sameDay(double s, Rating rating) {
        double increase = exp(W[17] * (rating.grade - 3 + W[18])) * pow(s, -W[19]);
        return s * (rating == Rating.AGAIN ? increase : max(1, increase));
    }

    private static double difficulty(double d, Rating rating) {
        double change = -W[6] * (rating.grade - 3) * (10 - d) / 9;
        return clampDifficulty(W[7] * initialDifficulty(EASY) + (1 - W[7]) * (d + change));
    }

    private static double initialDifficulty(int grade) {
        return W[4] - exp(W[5] * (grade - 1)) + 1;
    }

    private static double clampDifficulty(double d) {
        return min(max(d, 1), 10);
    }
}
