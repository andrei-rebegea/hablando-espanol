package dev.hablandoespanol.dele;

import java.util.Objects;

/**
 * One task of a DELE test.
 *
 * @param id          the stable identifier, for example {@code B2.P1.T4}
 * @param number      the task number within its test (the {@code 4} in {@code T4})
 * @param type        a short machine-friendly type, for example {@code gap-fill-3-options}
 * @param items       the number of scored items, or 0 for open production tasks and counts not recorded
 * @param description what the task asks for, in the project's own words (Romanian, shown to learners)
 * @param provenance  the source of this entry
 */
public record DeleTask(String id, int number, String type, int items, String description, Provenance provenance) {
    public DeleTask {
        Objects.requireNonNull(id);
        Objects.requireNonNull(type);
        Objects.requireNonNull(description);
        Objects.requireNonNull(provenance);
    }
}
