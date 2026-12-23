package dev.hablandoespanol.benchmark;

import java.util.List;

/**
 * What a model answered for one sentence, as stored in the results.
 *
 * @param corrected   the corrected sentence, or {@code null} when the answer did not follow the format
 * @param raw         the text of the answer when it did not follow the format, otherwise {@code null}
 * @param seconds     the time until the whole answer arrived
 */
record Answer(String id, int run, String corrected, List<Change> changes, String explanation, String raw,
              double seconds, Integer outputTokens) {

    /** A changed part; for a verb also its infinitive, tense and person ({@code Tense}, {@code Person} names). */
    record Change(String from, String to, String infinitive, String tense, String person) {
    }

    Answer {
        changes = changes == null ? List.of() : List.copyOf(changes);
    }
}
