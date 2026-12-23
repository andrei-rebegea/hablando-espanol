package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.writing.internal.ModelAnswer;

import java.util.List;

/**
 * What a model answered for one sentence, as stored in the results.
 *
 * @param corrected   the corrected sentence, or {@code null} when the answer did not follow the format
 * @param raw         the text of the answer when it did not follow the format, otherwise {@code null}
 * @param seconds     the time until the whole answer arrived
 */
record Answer(String id, int run, String corrected, List<ModelAnswer.Change> changes, String explanation, String raw,
              double seconds, Integer outputTokens) {

    Answer {
        changes = changes == null ? List.of() : List.copyOf(changes);
    }
}
