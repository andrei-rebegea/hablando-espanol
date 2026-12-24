package dev.hablandoespanol.benchmark.lessons;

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

/** The questions, checked against the lessons. The format is described in {@code benchmark/lessons/questions.yaml}. */
record QuestionSet(List<Question> questions) {

    /** @param name {@code questions}, or {@code questions-new} for the set that is used once, at the end */
    static QuestionSet load(String name, ConjugationEngine engine, Lessons lessons) {
        try (InputStream in = QuestionSet.class.getResourceAsStream("/benchmark/lessons/" + name + ".yaml")) {
            return parse(new Yaml(new SafeConstructor(new LoaderOptions())).load(in), engine, lessons);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static QuestionSet parse(Map<String, String> yaml, ConjugationEngine engine, Lessons lessons) {
        Map<String, Question> all = new LinkedHashMap<>();
        for (String[] f : rows(yaml.get("questions"))) {
            String id = f[0];
            check(id, f.length == 5 && !f[4].isEmpty(), "expected 5 fields");
            Question.Kind kind = Question.Kind.valueOf(f[1]);
            List<List<String>> needed = split(f[2], ",").stream().map(n -> split(n, "/")).toList();
            List<List<String>> facts = new ArrayList<>();
            for (String fact : split(f[3], ";")) {
                facts.addAll(fact.startsWith("@") ? forms(id, fact, engine) : List.of(split(fact, " / ")));
            }
            check(id, !facts.isEmpty(), "no facts");
            if (kind == Question.Kind.NONE) {
                check(id, needed.isEmpty(), "names a lesson but has no answer");
                facts.forEach(w -> lessons.texts().forEach((lesson, text) ->
                        check(id, !text.toLowerCase().contains(w.getFirst()), "'" + w.getFirst() + "' is in " + lesson)));
                facts.clear();
            } else {
                check(id, !needed.isEmpty(), "no lesson");
                needed.forEach(n -> n.forEach(l -> check(id, lessons.texts().containsKey(l), "unknown lesson " + l)));
                check(id, kind != Question.Kind.SEVERAL || needed.size() > 1, "needs several lessons");
                if (kind != Question.Kind.FORMS) {
                    String named = String.join("\n", needed.stream().flatMap(List::stream).map(lessons.texts()::get).toList());
                    facts.forEach(x -> check(id, Scoring.contains(named, x), "no named lesson contains " + x));
                }
            }
            check(id, all.put(id, new Question(id, kind, needed, List.copyOf(facts), f[4])) == null, "repeated id");
        }
        for (String[] f : rows(yaml.get("reviewed"))) {
            check(f[0], f.length == 4 && !f[3].isEmpty(), "a reviewed wording needs a reason");
            Question q = all.get(f[0]);
            check(f[0], q != null && q.facts().stream().anyMatch(x -> x.contains(f[1])), "unknown fact " + f[1]);
            all.put(q.id(), new Question(q.id(), q.kind(), q.needed(), q.facts().stream().map(x -> {
                List<String> more = new ArrayList<>(x);
                if (x.contains(f[1])) {
                    more.add(f[2]);
                }
                return List.copyOf(more);
            }).toList(), q.text()));
        }
        return new QuestionSet(List.copyOf(all.values()));
    }

    private static List<List<String>> forms(String id, String spec, ConjugationEngine engine) {
        String[] p = spec.substring(1).split(":");
        check(id, engine.knows(p[0]), "unknown verb " + p[0]);
        List<List<String>> forms = new ArrayList<>();
        for (Person person : Person.values()) {
            if (p.length == 2 || person.label().split("/")[0].equals(p[2])) {
                forms.add(engine.form(p[0], Tense.valueOf(p[1]), person).texts());
            }
        }
        check(id, !forms.isEmpty() && forms.stream().noneMatch(List::isEmpty), "no such form " + spec);
        return forms;
    }

    private static List<String> split(String text, String separator) {
        return Arrays.stream(text.split(separator)).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }

    private static List<String[]> rows(String block) {
        return block == null ? List.of() : block.lines().filter(l -> !l.isBlank())
                .map(l -> Arrays.stream(l.split("\\|", -1)).map(String::strip).toArray(String[]::new)).toList();
    }

    private static void check(String id, boolean ok, String message) {
        if (!ok) {
            throw new IllegalArgumentException("Invalid question " + id + ": " + message);
        }
    }
}
