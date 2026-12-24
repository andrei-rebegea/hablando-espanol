package dev.hablandoespanol.benchmark.lessons;

import java.util.List;

/**
 * What the model answered, as stored in the results.
 *
 * @param coverage {@code yes}, {@code partly} or {@code no}; {@code null} when the answer did not follow the format
 * @param lessons  the lessons that the answer names
 * @param given    the lessons that the model received
 * @param calls    the calls to the conjugation engine
 * @param seconds  from the question to the complete answer, with the search
 */
record GivenAnswer(String id, String coverage, String answer, List<String> lessons, List<String> given,
                   List<String> calls, double seconds, int promptTokens, int outputTokens) {
}
