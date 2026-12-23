package dev.hablandoespanol.review;

import java.time.LocalDate;
import java.util.List;

/**
 * Where a profile stands with its reviews.
 *
 * @param started   whether there is anything to schedule yet
 * @param due       the number of exercises due today
 * @param nextDate  the next day after today with exercises due, or {@code null}
 * @param nextCount the number of exercises due on that day
 * @param troubles  the verbs to watch, the most missed first
 */
public record ReviewOverview(boolean started, int due, LocalDate nextDate, int nextCount,
                             List<TroubleVerb> troubles) {
    public ReviewOverview {
        troubles = List.copyOf(troubles);
    }
}
