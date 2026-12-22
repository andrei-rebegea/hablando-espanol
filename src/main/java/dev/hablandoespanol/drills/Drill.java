package dev.hablandoespanol.drills;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/** The items generated for one attempt at a lesson. */
public record Drill(String lessonId, List<DrillItem> items) implements Serializable {

    /** The default number of items. */
    public static final int DEFAULT_SIZE = 15;

    public Drill {
        Objects.requireNonNull(lessonId);
        items = List.copyOf(items);
    }
}
