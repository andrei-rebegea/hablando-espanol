package dev.hablandoespanol.writing.internal;

import java.util.List;

/**
 * What the model answered for one sentence.
 *
 * @param corrected the corrected sentence, or {@code null} when the answer did not follow the format
 * @param raw       the text of the answer as it came
 * @param seconds   the time until the whole answer arrived
 */
public record ModelAnswer(String corrected, List<Change> changes, String explanation, String raw, double seconds,
                          Integer outputTokens) {

    /** A changed part; for a verb also its infinitive, tense and person ({@code Tense}, {@code Person} names). */
    public record Change(String from, String to, String infinitive, String tense, String person, String category) {
    }

    public ModelAnswer {
        changes = changes == null ? List.of() : List.copyOf(changes);
    }
}
