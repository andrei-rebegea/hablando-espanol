package dev.hablandoespanol.questions.internal;

import java.util.List;

/**
 * What the model answered.
 *
 * @param coverage one of the values of the instructions, or {@code null} when the answer does not follow the format
 * @param answer   the answer, or the raw text when it does not follow the format
 * @param lessons  the ids that the model named; they may not exist
 * @param calls    the calls to the engine: "tener PRETERITE", or "tener all" for every tense
 */
public record ModelReply(String coverage, String answer, List<String> lessons, List<String> calls, String raw,
                         int promptTokens, int outputTokens) {
}
