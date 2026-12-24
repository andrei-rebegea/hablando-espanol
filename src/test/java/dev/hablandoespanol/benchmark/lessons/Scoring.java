package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.conjugation.ConjugationEngine;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Scores one answer without a language model. */
record Scoring(Result result, List<List<String>> missing, boolean lessonGiven, boolean sourceRight, List<String> invented) {

    enum Result {
        /** All facts are there; for a question without an answer: the model said so. */
        RIGHT,
        /** Answered, but a fact is missing. */
        INCOMPLETE,
        /** Said that the lessons do not answer, although they do. */
        REFUSED,
        /** Answered a question that the lessons do not answer. */
        INVENTED,
        /** Not in the requested format. */
        INVALID
    }

    private static final Pattern WORD = Pattern.compile("(?<![\\p{L}-])\\p{L}+")   /* not an ending such as "-íamos" */;

    static Scoring of(Question q, GivenAnswer a, ConjugationEngine engine) {
        boolean given = a.given().stream().anyMatch(q::isRight);
        if (a.coverage() == null) {
            return new Scoring(Result.INVALID, List.of(), given, false, List.of());
        }
        boolean refused = a.coverage().equals("no");
        List<List<String>> missing = q.facts().stream().filter(f -> !contains(a.answer(), f)).toList();
        boolean source = !a.lessons().isEmpty() && a.given().containsAll(a.lessons())
                && a.lessons().stream().anyMatch(q::isRight);
        List<String> invented = WORD.matcher(a.answer().toLowerCase()).results().map(m -> m.group())
                .filter(w -> !engine.regularised(w).isEmpty() && engine.recognise(w).isEmpty()).distinct().toList();
        Result result;
        if (q.kind() == Question.Kind.NONE) {
            result = refused ? Result.RIGHT : Result.INVENTED;
        } else if (refused) {
            result = Result.REFUSED;
        } else {
            result = missing.isEmpty() ? Result.RIGHT : Result.INCOMPLETE;
        }
        return new Scoring(result, refused ? List.of() : missing, given, source, invented);
    }

    /** Whether the text has one of the wordings as whole words, in any letter case; a final * allows any ending. */
    static boolean contains(String text, List<String> wordings) {
        String plain = normal(text);
        return wordings.stream().anyMatch(w -> {
            boolean prefix = w.endsWith("*");
            String wording = normal(prefix ? w.substring(0, w.length() - 1) : w);
            // "*" is also Markdown, so normal() removes it; the ending was looked at before.
            Matcher m = Pattern.compile((Character.isLetterOrDigit(wording.charAt(0)) ? "(?<![\\p{L}\\d])" : "")
                    + Pattern.quote(wording) + (prefix ? "" : "(?![\\p{L}\\d])")).matcher(plain);
            return m.find();
        });
    }

    private static String normal(String text) {
        return text.toLowerCase().replace('ş', 'ș').replace('ţ', 'ț').replaceAll("[*_`]", "").replaceAll("\\s+", " ");
    }
}
