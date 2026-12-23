package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.ConjugatedForm;
import dev.hablandoespanol.conjugation.Paradigm;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.RecognisedForm;
import dev.hablandoespanol.conjugation.RegularisedForm;
import dev.hablandoespanol.conjugation.Tense;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Finds verbs by a written form. One index holds every real form of the catalog; the other holds the forms that
 * irregular verbs would have if they were regular, without real forms and without the words listed in
 * {@code conjugation/real-words.txt}. Immutable.
 */
public final class FormIndex {

    static final String REAL_WORDS = "conjugation/real-words.txt";

    private static final Locale SPANISH = Locale.of("es");
    /** Shorter words are too often something else ("o", "en", "son"). */
    private static final int SHORTEST = 4;

    private final Map<String, List<RecognisedForm>> real = new HashMap<>();
    private final Map<String, List<RegularisedForm>> regularised = new HashMap<>();

    /**
     * @param infinitives the verbs of the catalog
     * @param actual      gives the paradigm of a verb
     * @param regular     gives the paradigm the verb would have if it were regular
     */
    public FormIndex(Collection<String> infinitives, Function<String, Paradigm> actual,
                     Function<String, Paradigm> regular) {
        Set<String> others = readRealWords();
        List<String> verbs = infinitives.stream().sorted().toList();
        for (String verb : verbs) {
            Paradigm paradigm = actual.apply(verb);
            others.add(paradigm.participle());
            others.add(paradigm.gerund());
            others.add(verb);
            for (Tense tense : Tense.values()) {
                for (Person person : Person.values()) {
                    for (String text : paradigm.form(tense, person).texts()) {
                        real.computeIfAbsent(key(text), k -> new ArrayList<>(1))
                                .add(new RecognisedForm(verb, tense, person));
                    }
                }
            }
        }
        for (String verb : verbs) {
            Paradigm right = actual.apply(verb);
            Paradigm wrong = regular.apply(verb);
            for (Tense tense : Tense.values()) {
                if (tense.isCompound() || tense == Tense.IMPERATIVE_NEGATIVE) {
                    continue;   // "no" or "haber" plus a word that is covered elsewhere
                }
                for (Person person : Person.values()) {
                    ConjugatedForm form = right.form(tense, person);
                    if (form.exists()) {
                        for (String text : wrong.form(tense, person).texts()) {
                            add(text, new RegularisedForm(verb, tense, person, form.text()), others);
                        }
                    }
                }
            }
            add(wrong.participle(), new RegularisedForm(verb, null, null, right.participle()), others);
        }
        real.replaceAll((k, v) -> List.copyOf(v));
        regularised.replaceAll((k, v) -> List.copyOf(v));
    }

    private void add(String text, RegularisedForm form, Set<String> others) {
        String key = key(text);
        if (key.length() >= SHORTEST && !real.containsKey(key) && !others.contains(key)) {
            regularised.computeIfAbsent(key, k -> new ArrayList<>(1)).add(form);
        }
    }

    public List<RecognisedForm> recognise(String form) {
        return real.getOrDefault(key(form), List.of());
    }

    public List<RegularisedForm> regularised(String word) {
        return regularised.getOrDefault(key(word), List.of());
    }

    Set<String> regularisedWords() {
        return Set.copyOf(regularised.keySet());
    }

    private static String key(String text) {
        return text.strip().replaceAll("\\s+", " ").toLowerCase(SPANISH);
    }

    private static Set<String> readRealWords() {
        try (InputStream in = FormIndex.class.getClassLoader().getResourceAsStream(REAL_WORDS)) {
            if (in == null) {
                throw new IllegalStateException("Not found on the classpath: " + REAL_WORDS);
            }
            Set<String> words = new HashSet<>();
            new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines()
                    .filter(l -> !l.startsWith("#")).flatMap(l -> List.of(l.strip().split("\\s+")).stream())
                    .filter(w -> !w.isEmpty()).forEach(words::add);
            return words;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
