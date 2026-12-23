package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Paradigm;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Scores answers by comparing them with the test set. No language model is involved. */
final class Scorer {

    enum Score {
        /** A mistake corrected in an accepted way. */
        FIXED,
        /** A mistake left as it was. */
        MISSED,
        /** A sentence with a mistake changed into something that is not accepted. */
        WRONGLY_CHANGED,
        /** A correct sentence left as it was. */
        KEPT,
        /** A correct sentence changed. */
        WRONGLY_CORRECTED,
        /** The answer did not follow the format. */
        INVALID
    }

    private Scorer() {
    }

    static Score score(TestSet.Entry entry, Answer answer) {
        if (answer.corrected() == null || answer.corrected().isBlank()) {
            return Score.INVALID;
        }
        boolean unchanged = same(entry.text(), answer.corrected());
        if (!entry.hasMistake()) {
            return unchanged ? Score.KEPT : Score.WRONGLY_CORRECTED;
        }
        if (unchanged) {
            return Score.MISSED;
        }
        return entry.accepted().stream().anyMatch(a -> same(a, answer.corrected()))
                ? Score.FIXED : Score.WRONGLY_CHANGED;
    }

    /** Whether two sentences are equal, ignoring letter case, extra spaces and final punctuation. */
    static boolean same(String a, String b) {
        return normalize(a).equals(normalize(b));
    }

    private static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ")
                .replaceAll("[.!?…]+$", "").strip().toLowerCase(Locale.of("es"));
    }

    static boolean containsWords(String sentence, String words) {
        String s = " " + normalize(sentence).replaceAll("[^\\p{L}\\p{N}]+", " ").strip() + " ";
        return s.contains(" " + normalize(words) + " ");
    }

    /**
     * Whether the conjugation engine rejects a verb form that the model proposed: the form is not what the engine
     * gives for the verb, tense and person that the model itself named. False when the model named no known verb.
     */
    static boolean engineRejects(Answer answer, ConjugationEngine engine) {
        return answer.changes().stream().anyMatch(c -> rejects(c, engine));
    }

    private static boolean rejects(Answer.Change c, ConjugationEngine engine) {
        if (c.infinitive() == null || c.infinitive().isBlank() || c.to() == null) {
            return false;
        }
        try {
            String verb = c.infinitive().strip().toLowerCase(Locale.of("es"));
            Paradigm p = engine.paradigm(verb);
            if (!p.inCatalog()) {
                return false;
            }
            List<String> expected = p.form(Tense.valueOf(c.tense()), Person.valueOf(c.person())).texts();
            return expected.stream().noneMatch(f -> containsWords(c.to(), f));
        } catch (IllegalArgumentException | NullPointerException e) {
            return false;
        }
    }
}
