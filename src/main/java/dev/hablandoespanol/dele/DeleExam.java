package dev.hablandoespanol.dele;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The structure of one DELE exam level.
 *
 * @param level             the level
 * @param passTotal         the minimum total score to pass (out of 100)
 * @param groupMinimum      the minimum score in each grading group
 * @param tests             the four tests in order
 * @param provenance        the source of the level entry (including its pass rule)
 */
public record DeleExam(DeleLevel level, int passTotal, int groupMinimum, List<DeleTest> tests,
                       Provenance provenance) {
    public DeleExam {
        Objects.requireNonNull(level);
        tests = List.copyOf(tests);
        Objects.requireNonNull(provenance);
    }

    public Optional<DeleTest> test(String id) {
        return tests.stream().filter(t -> t.id().equals(id)).findFirst();
    }

    /** The tests of grading group 1 or 2, in order. */
    public List<DeleTest> group(int group) {
        return tests.stream().filter(t -> t.group() == group).toList();
    }

    /**
     * Applies the pass rule: APTO when the total reaches {@link #passTotal()} and every grading group reaches
     * {@link #groupMinimum()}. Groups do not compensate each other.
     *
     * @param scores the score of every test, by test id ({@code P1} .. {@code P4})
     * @throws IllegalArgumentException when a test score is missing, unknown or out of range
     */
    public ExamResult result(Map<String, Integer> scores) {
        for (String id : scores.keySet()) {
            if (test(id).isEmpty()) {
                throw new IllegalArgumentException("DELE " + level + " has no test " + id);
            }
        }
        int total = 0;
        Map<Integer, Integer> groups = new HashMap<>();
        for (DeleTest test : tests) {
            Integer score = scores.get(test.id());
            if (score == null) {
                throw new IllegalArgumentException("Missing score for DELE " + level + " test " + test.id());
            }
            if (score < 0 || score > test.points()) {
                throw new IllegalArgumentException("Score " + score + " for " + test.id() + " is outside 0.."
                        + test.points());
            }
            total += score;
            groups.merge(test.group(), score, Integer::sum);
        }
        boolean groupsPass = groups.values().stream().allMatch(g -> g >= groupMinimum);
        Verdict verdict = total >= passTotal && groupsPass ? Verdict.APTO : Verdict.NO_APTO;
        return new ExamResult(total, groups, verdict);
    }
}
