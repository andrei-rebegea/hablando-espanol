package dev.hablandoespanol.benchmark.lessons;

import java.util.List;

/**
 * A question of the benchmark.
 *
 * @param needed the lessons that answer it: every element is needed, and any lesson of an element is enough
 * @param facts  what a right answer must contain: every element, in any of its wordings
 */
record Question(String id, Kind kind, List<List<String>> needed, List<List<String>> facts, String text) {

    enum Kind { ONE, SEVERAL, FORMS, PART, NONE }

    /** Counts in the limits for answerable questions. */
    boolean answerable() {
        return kind != Kind.NONE && kind != Kind.PART;
    }

    boolean isRight(String lesson) {
        return needed.stream().anyMatch(n -> n.contains(lesson));
    }

    /** The share of the needed lessons that were found. */
    double recall(List<String> found) {
        return needed.stream().filter(n -> n.stream().anyMatch(found::contains)).count() / (double) needed.size();
    }
}
