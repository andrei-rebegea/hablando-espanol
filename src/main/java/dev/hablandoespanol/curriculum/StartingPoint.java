package dev.hablandoespanol.curriculum;

import java.util.Optional;

/**
 * Where a learner at a given level starts.
 *
 * @param lesson       the suggested first lesson, empty when there is no content for the level
 * @param availability whether lessons exist for the learner's own level
 */
public record StartingPoint(Optional<Lesson> lesson, Availability availability) {

    public enum Availability {
        /** Lessons exist for the learner's level; {@code lesson} is its first lesson. */
        AVAILABLE,
        /** No lessons for the level yet, but for the next level up: {@code lesson} is the first of those. */
        BELOW_AVAILABLE_CONTENT,
        /** No lessons for the level or above yet. */
        NOT_AVAILABLE
    }
}
