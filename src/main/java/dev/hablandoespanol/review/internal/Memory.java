package dev.hablandoespanol.review.internal;

import java.time.LocalDate;

/**
 * The FSRS state of one card.
 *
 * @param stability  days until the probability of remembering falls to 90%
 * @param difficulty from 1 (easy) to 10 (hard)
 * @param reviewed   the day of the last answer
 */
record Memory(double stability, double difficulty, LocalDate reviewed) {
}
