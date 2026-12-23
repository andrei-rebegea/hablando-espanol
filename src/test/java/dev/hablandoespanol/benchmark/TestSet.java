package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The sentences of the benchmark. The format is described at the top of {@code benchmark/corrections.yaml}. */
record TestSet(List<Entry> entries) {

    enum Category {
        VERB_FORM, SER_ESTAR, TENSE, SUBJUNCTIVE, PREPOSITION, PERSONAL_A, ARTICLE_GENDER, PRONOUN
    }

    /** A sentence; {@code category} is null and {@code accepted} empty when it has no mistake. */
    record Entry(String id, Category category, String text, List<String> accepted) {
        boolean hasMistake() {
            return category != null;
        }
    }

    private static final Map<String, Tense> TENSES = Map.of("presente", Tense.PRESENT_INDICATIVE,
            "perfecto", Tense.PRESENT_PERFECT, "indefinido", Tense.PRETERITE, "imperfecto", Tense.IMPERFECT,
            "subjuntivo", Tense.PRESENT_SUBJUNCTIVE, "subjuntivo-imperfecto", Tense.IMPERFECT_SUBJUNCTIVE);
    private static final Map<String, Person> PERSONS = Map.of("yo", Person.YO, "tú", Person.TU, "él", Person.EL,
            "nosotros", Person.NOSOTROS, "vosotros", Person.VOSOTROS, "ellos", Person.ELLOS);

    static TestSet loadDefault() {
        return load("corrections");
    }

    /** @param name {@code corrections}, or {@code corrections-new} for the set that was not used for tuning */
    static TestSet load(String name) {
        try (InputStream in = TestSet.class.getResourceAsStream("/benchmark/" + name + ".yaml")) {
            return parse(new Yaml(new SafeConstructor(new LoaderOptions())).load(in), new ConjugationEngine());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static TestSet parse(Map<String, String> yaml, ConjugationEngine engine) {
        Map<String, Entry> entries = new LinkedHashMap<>();
        for (String[] f : rows(yaml.get("mistakes"))) {
            String id = f[0];
            check(id, f.length == 4 || f.length == 5, "expected 4 or 5 fields");
            List<String> accepted = Arrays.stream(f[3].split(" / ")).map(String::strip).filter(s -> !s.isEmpty())
                    .toList();
            check(id, !accepted.isEmpty(), "no accepted correction");
            check(id, accepted.stream().noneMatch(a -> Scorer.same(a, f[2])), "the original is listed as a correction");
            if (f.length == 5) {
                List<String> forms = forms(id, f[4], engine);
                check(id, accepted.stream().allMatch(a -> forms.stream().anyMatch(x -> Scorer.containsWords(a, x))),
                        "a correction has none of the verb forms " + forms);
            }
            check(id, entries.put(id, new Entry(id, Category.valueOf(f[1]), f[2], accepted)) == null, "repeated id");
        }
        for (String[] f : rows(yaml.get("correct"))) {
            check(f[0], f.length == 2, "expected 2 fields");
            check(f[0], entries.put(f[0], new Entry(f[0], null, f[1], List.of())) == null, "repeated id");
        }
        for (String[] f : rows(yaml.get("reviewed"))) {
            check(f[0], f.length == 3 && !f[2].isEmpty(), "a reviewed correction needs a reason");
            Entry e = entries.get(f[0]);
            check(f[0], e != null && e.hasMistake(), "not a sentence with a mistake");
            List<String> accepted = new ArrayList<>(e.accepted());
            accepted.add(f[1]);
            entries.put(e.id(), new Entry(e.id(), e.category(), e.text(), List.copyOf(accepted)));
        }
        return new TestSet(List.copyOf(entries.values()));
    }

    private static List<String> forms(String id, String field, ConjugationEngine engine) {
        List<String> forms = new ArrayList<>();
        for (String spec : field.split(",")) {
            String[] p = spec.strip().split(" ");
            check(id, p.length == 3 && TENSES.containsKey(p[1]) && PERSONS.containsKey(p[2]), "bad form: " + spec);
            check(id, engine.knows(p[0]), "unknown verb " + p[0]);
            forms.addAll(engine.form(p[0], TENSES.get(p[1]), PERSONS.get(p[2])).texts());
        }
        return forms;
    }

    private static List<String[]> rows(String block) {
        return block == null ? List.of() : block.lines().filter(l -> !l.isBlank())
                .map(l -> Arrays.stream(l.split("\\|", -1)).map(String::strip).toArray(String[]::new)).toList();
    }

    private static void check(String id, boolean ok, String message) {
        if (!ok) {
            throw new IllegalArgumentException("Invalid benchmark entry " + id + ": " + message);
        }
    }
}
