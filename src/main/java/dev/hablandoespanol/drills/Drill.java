package dev.hablandoespanol.drills;

import java.io.Serializable;
import java.util.List;

/**
 * The items of one attempt at a lesson or at a review.
 *
 * @param lessonId the lesson, or {@code null} for a review, whose items come from several lessons
 */
public record Drill(String lessonId, List<DrillItem> items) implements Serializable {

    /** The default number of items. */
    public static final int DEFAULT_SIZE = 15;

    public Drill {
        items = List.copyOf(items);
        if (items.isEmpty()) {
            throw new IllegalArgumentException("A drill needs at least one item");
        }
    }

    /** A drill with items from any lessons. */
    public static Drill review(List<DrillItem> items) {
        return new Drill(null, items);
    }

    public boolean isReview() {
        return lessonId == null;
    }
}
