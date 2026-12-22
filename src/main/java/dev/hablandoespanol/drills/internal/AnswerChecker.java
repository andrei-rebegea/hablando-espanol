package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.conjugation.ConjugatedForm;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Paradigm;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.drills.CheckResult;
import dev.hablandoespanol.drills.DrillItem;
import dev.hablandoespanol.drills.Outcome;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Checks an answer against the conjugation engine: correct (any variant), a real form of the same verb for
 * another tense or person, correct except for accent marks, or wrong (checked in that order). For pronominal verbs an answer without the
 * reflexive pronoun is wrong, and the missing pronoun is named.
 */
public final class AnswerChecker {

    private static final Locale SPANISH = Locale.of("es");
    private static final Set<String> REFLEXIVE_PRONOUNS = Set.of("me", "te", "se", "nos", "os");

    private final ConjugationEngine engine;

    public AnswerChecker(ConjugationEngine engine) {
        this.engine = engine;
    }

    public CheckResult check(DrillItem item, String answer) {
        Paradigm paradigm = engine.paradigm(item.verb());
        ConjugatedForm expected = paradigm.form(item.tense(), item.person());
        String given = normalize(answer);
        String shown = expected.text();

        if (expected.texts().stream().map(AnswerChecker::normalize).anyMatch(given::equals)) {
            return result(answer, Outcome.CORRECT, shown, null, null, null);
        }
        for (String variant : expected.texts()) {
            List<String> words = new ArrayList<>(Arrays.asList(normalize(variant).split(" ")));
            List<String> pronouns = words.stream().filter(REFLEXIVE_PRONOUNS::contains).toList();
            if (pronouns.size() == 1) {
                words.remove(pronouns.getFirst());
                if (String.join(" ", words).equals(given)) {
                    return result(answer, Outcome.WRONG, shown, null, null, pronouns.getFirst());
                }
            }
        }
        record Match(Tense tense, Person person) {
        }
        List<Match> matches = new ArrayList<>();
        for (Tense tense : Tense.values()) {
            for (Person person : Person.values()) {
                ConjugatedForm form = paradigm.form(tense, person);
                if (form.texts().stream().map(AnswerChecker::normalize).anyMatch(given::equals)) {
                    matches.add(new Match(tense, person));
                }
            }
        }
        if (!matches.isEmpty()) {
            // Prefer the form closest to the item: same tense (another person), then same person.
            Match best = matches.stream().min(Comparator
                    .comparing((Match m) -> m.tense() != item.tense())
                    .thenComparing(m -> m.person() != item.person())).orElseThrow();
            return result(answer, Outcome.OTHER_FORM, shown, best.tense(), best.person(), null);
        }
        // After the real forms: "hablo" for "habló" is another form (presente, yo), not a missing accent.
        String givenBare = stripAccents(given);
        if (expected.texts().stream().map(t -> stripAccents(normalize(t))).anyMatch(givenBare::equals)) {
            return result(answer, Outcome.ACCENT_ONLY, shown, null, null, null);
        }
        return result(answer, Outcome.WRONG, shown, null, null, null);
    }

    private static CheckResult result(String answer, Outcome outcome, String expected, Tense tense, Person person,
                                      String pronoun) {
        return new CheckResult(answer, outcome, expected, tense, person, pronoun);
    }

    /** Lower case, surrounding spaces removed, inner runs of spaces collapsed. */
    static String normalize(String s) {
        return s == null ? "" : s.strip().replaceAll("\\s+", " ").toLowerCase(SPANISH);
    }

    /** Removes accent marks and the diaeresis, keeping ñ. */
    static String stripAccents(String s) {
        String decomposed = Normalizer.normalize(s.replace('ñ', '\u0001'), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").replace('\u0001', 'ñ');
    }
}
