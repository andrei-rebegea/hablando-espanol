package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Mood;
import dev.hablandoespanol.conjugation.Paradigm;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.RecognisedForm;
import dev.hablandoespanol.conjugation.RegularisedForm;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.writing.FormCheck;
import dev.hablandoespanol.writing.MistakeCategory;
import dev.hablandoespanol.writing.WritingMistake;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Turns the answer of the model into mistakes that say how far they can be trusted. What changed is found by comparing
 * the sentences, verb forms are checked by the conjugation engine, and only what code cannot decide is taken from the
 * model.
 */
@Component
public class CorrectionChecker {

    private static final Locale SPANISH = Locale.of("es");
    private static final Set<String> SER_ESTAR = Set.of("ser", "estar");
    private static final List<String> ATTACHED_PRONOUNS =
            List.of("me", "te", "se", "nos", "os", "lo", "la", "los", "las", "le", "les");

    private static final Set<String> CLITICS = Set.of("me", "te", "se", "nos", "os", "lo", "los", "la", "las", "le",
            "les");
    /** Never a verb here, although "para", "sobre", "entre" and "una" are also forms of verbs. */
    private static final Set<String> FUNCTION_WORDS = Set.of("a", "al", "ante", "con", "contra", "de", "del", "desde",
            "en", "entre", "hacia", "hasta", "para", "por", "sin", "sobre", "el", "la", "los", "las", "lo", "un", "una",
            "unos", "unas", "me", "te", "se", "nos", "os", "le", "les", "mí", "ti", "sí", "yo", "tú", "él", "ella",
            "nosotros", "vosotros", "ellos", "ellas", "conmigo", "contigo", "consigo", "mi", "tu", "su", "mis", "tus",
            "sus", "que", "si", "no", "y", "o", "muy");

    private final ConjugationEngine engine;

    public CorrectionChecker(ConjugationEngine engine) {
        this.engine = engine;
    }

    /** The mistakes of a corrected sentence, in order. */
    public List<WritingMistake> mistakes(String original, ModelAnswer answer) {
        TextDiff diff = new TextDiff(original, answer.corrected());
        return diff.wordHunks().stream().flatMap(h -> split(diff, h).stream()).map(h -> mistake(diff, h, answer.changes())).toList();
    }

    /**
     * Two mistakes next to each other make one changed part: "veo" to "vi a". When only small words were added at one
     * end, they become a mistake of their own.
     */
    private static List<TextDiff.Hunk> split(TextDiff diff, TextDiff.Hunk h) {
        List<String> before = diff.originalWords(h);
        List<String> after = diff.correctedWords(h);
        int extra = after.size() - before.size();
        if (before.isEmpty() || extra <= 0 || before.stream().anyMatch(w -> onlyFunctionWords(List.of(w)))
                || after.size() != h.toEnd() - h.to()) {
            return List.of(h);
        }
        int same = before.size();
        if (onlyFunctionWords(after.subList(same, after.size())) && !onlyFunctionWords(after.subList(0, same))) {
            return List.of(new TextDiff.Hunk(h.from(), h.fromEnd(), h.to(), h.to() + same),
                    new TextDiff.Hunk(h.fromEnd(), h.fromEnd(), h.to() + same, h.toEnd()));
        }
        if (onlyFunctionWords(after.subList(0, extra)) && !onlyFunctionWords(after.subList(extra, after.size()))) {
            return List.of(new TextDiff.Hunk(h.from(), h.from(), h.to(), h.to() + extra),
                    new TextDiff.Hunk(h.from(), h.fromEnd(), h.to() + extra, h.toEnd()));
        }
        return List.of(h);
    }

    private WritingMistake mistake(TextDiff diff, TextDiff.Hunk h, List<ModelAnswer.Change> changes) {
        List<String> before = diff.originalWords(h);
        List<String> after = diff.correctedWords(h);
        String from = String.join(" ", before);
        String to = String.join(" ", after);
        Optional<ModelAnswer.Change> change = changes.stream()
                .filter(c -> shares(c.to(), after) || shares(c.from(), before)).findFirst();
        String named = change.map(c -> verb(c.infinitive())).orElse("");

        List<RecognisedForm> old = readings(before, diff.wordBefore(h, true));
        List<RecognisedForm> found = readings(after, diff.wordBefore(h, false));
        // Many nouns are also verb forms, so a reading counts only if the model named a verb, or if the old and the new
        // word belong to the same verb.
        List<RecognisedForm> form = found.stream().filter(r -> r.infinitive().equals(named)).toList();
        if (form.isEmpty()) {
            Set<String> verbs = old.stream().map(RecognisedForm::infinitive).collect(Collectors.toSet());
            regularised(before).forEach(r -> verbs.add(r.infinitive()));
            form = found.stream().filter(r -> verbs.contains(r.infinitive())).toList();
        }
        if (form.isEmpty() && !named.isEmpty()) {
            form = found;   // the model named another verb than the engine: the engine decides
        }
        MistakeCategory category = category(before, after, old, form).orElseGet(() -> change
                .map(c -> parse(MistakeCategory.class, c.category())).orElse(MistakeCategory.OTHER));

        if (!form.isEmpty()) {
            List<RecognisedForm> meant = meant(form, change.orElse(null));
            return new WritingMistake(from, to, category, common(meant, RecognisedForm::infinitive),
                    common(meant, RecognisedForm::tense), common(meant, RecognisedForm::person), FormCheck.CONFIRMED, null);
        }
        // The model also names the verb that governs a preposition ("vi a tu hermana": ver), so an unknown word is a
        // contradiction only where a content word was replaced.
        if (!named.isEmpty() && after.size() == 1 && !onlyFunctionWords(after) && !onlyFunctionWords(before)
                && contradicts(named, after.getFirst())) {
            return new WritingMistake(from, to, category, named, null, null, FormCheck.UNCERTAIN,
                    suggestion(named, change.orElseThrow()));
        }
        return new WritingMistake(from, to, category, null, null, null, FormCheck.NOT_CHECKED, null);
    }

    /**
     * The readings that fit: the one the model means, or all of them. The imperative is left out when there is another
     * reading, because "está" is hardly ever an order.
     */
    private static List<RecognisedForm> meant(List<RecognisedForm> forms, ModelAnswer.Change change) {
        if (change != null) {
            List<RecognisedForm> same = forms.stream().filter(r -> r.tense().name().equals(change.tense())
                    && r.person().name().equals(change.person())).toList();
            if (!same.isEmpty()) {
                return same;
            }
        }
        List<RecognisedForm> others = forms.stream().filter(r -> r.tense().mood() != Mood.IMPERATIVE).toList();
        return others.isEmpty() ? forms : others;
    }

    /** The value that all readings share, or {@code null}. */
    private static <T> T common(List<RecognisedForm> forms, Function<RecognisedForm, T> part) {
        List<T> values = forms.stream().map(part).distinct().toList();
        return values.size() == 1 ? values.getFirst() : null;
    }

    private static boolean onlyFunctionWords(List<String> words) {
        return words.stream().allMatch(w -> FUNCTION_WORDS.contains(w.toLowerCase(SPANISH)));
    }

    /** What code can decide on its own; empty when the kind of mistake is up to the model. */
    private Optional<MistakeCategory> category(List<String> before, List<String> after, List<RecognisedForm> old,
                                               List<RecognisedForm> form) {
        List<String> added = after.stream().map(w -> w.toLowerCase(SPANISH)).filter(CLITICS::contains)
                .filter(w -> before.stream().noneMatch(w::equalsIgnoreCase)).toList();
        boolean missing = before.isEmpty() && after.size() == 1;
        boolean article = added.size() == 1 && Set.of("la", "los", "las", "lo").contains(added.getFirst());
        if (added.size() == 1 && !article && (missing || after.size() == 2 && before.size() == 2
                && !engine.recognise(after.getLast()).isEmpty())) {
            return Optional.of(MistakeCategory.PRONOUN);   // "se levantan", "me gusta"
        }
        if (form.isEmpty()) {
            boolean accents = !before.isEmpty() && before.size() == after.size()
                    && bare(String.join(" ", before)).equals(bare(String.join(" ", after)));
            return accents ? Optional.of(MistakeCategory.SPELLING) : Optional.empty();
        }
        Set<String> verbs = form.stream().map(RecognisedForm::infinitive).collect(Collectors.toSet());
        if (old.isEmpty()) {
            return before.size() == 1 && after.size() == 1 ? Optional.of(MistakeCategory.VERB_FORM) : Optional.empty();
        }
        List<RecognisedForm> same = old.stream().filter(r -> verbs.contains(r.infinitive())).toList();
        if (same.isEmpty()) {
            boolean both = SER_ESTAR.containsAll(verbs)
                    && old.stream().map(RecognisedForm::infinitive).anyMatch(SER_ESTAR::contains);
            return both ? Optional.of(MistakeCategory.SER_ESTAR) : Optional.empty();
        }
        Set<Tense> tenses = same.stream().map(RecognisedForm::tense).collect(Collectors.toSet());
        if (form.stream().anyMatch(r -> tenses.contains(r.tense()))) {
            return Optional.of(MistakeCategory.VERB_FORM);   // the same tense: another person
        }
        boolean toSubjunctive = form.stream().anyMatch(r -> r.tense().mood() == Mood.SUBJUNCTIVE)
                && same.stream().noneMatch(r -> r.tense().mood() == Mood.SUBJUNCTIVE);
        boolean fromSubjunctive = same.stream().allMatch(r -> r.tense().mood() == Mood.SUBJUNCTIVE)
                && form.stream().anyMatch(r -> r.tense().mood() == Mood.INDICATIVE);
        return Optional.of(toSubjunctive || fromSubjunctive ? MistakeCategory.SUBJUNCTIVE : MistakeCategory.TENSE);
    }

    /** The readings of one verb form: one word, or a form of haber and a participle, which can start before the change. */
    private List<RecognisedForm> readings(List<String> words, String wordBefore) {
        if (words.size() > 2 || onlyFunctionWords(words)) {
            return List.of();
        }
        if (words.size() == 2) {
            return engine.recognise(String.join(" ", words));
        }
        List<RecognisedForm> compound = wordBefore.isEmpty() ? List.of()
                : engine.recognise(wordBefore + " " + words.getFirst()).stream().filter(r -> r.tense().isCompound())
                .toList();
        return compound.isEmpty() ? engine.recognise(words.getFirst()) : compound;
    }

    private List<RegularisedForm> regularised(List<String> words) {
        return words.size() == 1 ? engine.regularised(words.getFirst()) : List.of();
    }

    /** Whether the engine knows the verb and the word is none of its forms. */
    private boolean contradicts(String infinitive, String word) {
        try {
            if (!engine.knows(infinitive)) {
                return false;
            }
            Paradigm p = engine.paradigm(infinitive);
            String w = word.toLowerCase(SPANISH);
            return !w.equals(infinitive) && !w.equals(p.gerund()) && !w.equals(p.participle())
                    && ATTACHED_PRONOUNS.stream().noneMatch(w::endsWith);
        } catch (IllegalArgumentException e) {
            return false;   // the model did not name an infinitive
        }
    }

    private String suggestion(String infinitive, ModelAnswer.Change change) {
        Tense tense = parse(Tense.class, change.tense());
        Person person = parse(Person.class, change.person());
        if (tense == null || person == null) {
            return null;
        }
        var form = engine.form(infinitive, tense, person);
        return form.exists() ? form.text() : null;
    }

    /**
     * Verb forms of a sentence that do not exist but follow the regular pattern, with the right form:
     * "dormieron → durmieron". Empty when there are none. Names inside the sentence are skipped.
     */
    public Optional<String> hint(String sentence) {
        List<String> words = TextDiff.wordsOf(sentence);
        Set<String> hints = new LinkedHashSet<>();
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            if (i > 0 && Character.isUpperCase(word.charAt(0))) {
                continue;
            }
            String right = engine.regularised(word).stream().map(RegularisedForm::right).distinct()
                    .collect(Collectors.joining(" / "));
            if (!right.isEmpty()) {
                hints.add(word.toLowerCase(SPANISH) + " → " + right);
            }
        }
        return hints.isEmpty() ? Optional.empty() : Optional.of(String.join(", ", hints));
    }

    private static boolean shares(String text, List<String> words) {
        List<String> given = text == null ? List.of() : new ArrayList<>(TextDiff.wordsOf(text));
        return words.stream().anyMatch(w -> given.stream().anyMatch(w::equalsIgnoreCase));
    }

    private static String verb(String infinitive) {
        String v = infinitive == null ? "" : infinitive.strip().toLowerCase(SPANISH);
        return v.matches(".*[aeií]rse") ? v.substring(0, v.length() - 2) : v;
    }

    private static String bare(String s) {
        return Normalizer.normalize(s.toLowerCase(SPANISH).replace('ñ', '\u0001'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String name) {
        try {
            return name == null ? null : Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
