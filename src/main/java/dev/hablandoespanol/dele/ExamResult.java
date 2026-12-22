package dev.hablandoespanol.dele;

import java.util.Map;

/**
 * The outcome of applying a level's pass rule to a set of test scores.
 *
 * @param total       the sum of all test scores
 * @param groupScores the score of each grading group (1 and 2)
 * @param verdict     APTO or NO APTO
 */
public record ExamResult(int total, Map<Integer, Integer> groupScores, Verdict verdict) {
    public ExamResult {
        groupScores = Map.copyOf(groupScores);
    }
}
