package dev.hablandoespanol.curriculum.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.GrammarTarget;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.LessonExplanation;
import dev.hablandoespanol.curriculum.LessonExplanations;
import dev.hablandoespanol.curriculum.MarkedText;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads and validates the lesson explanations. File format: a map from lesson id to {@code rules} (list),
 * optional {@code vosotros} (a rule shown only to Castilian learners), {@code table} (verbs) and
 * {@code examples} (list of {@code es} + {@code ro}). Asterisks highlight text; in {@code es} they mark verb
 * forms, which must be forms of the lesson's verbs and tenses.
 */
public final class ExplanationLoader {

    public static final String RESOURCE = "curriculum/explanations.yaml";

    private static final Locale SPANISH = Locale.of("es");
    private static final int MIN_EXAMPLES = 2;

    private final ConjugationEngine engine;

    public ExplanationLoader(ConjugationEngine engine) {
        this.engine = engine;
    }

    public LessonExplanations loadDefault(Curriculum curriculum) {
        InputStream in = ExplanationLoader.class.getClassLoader().getResourceAsStream(RESOURCE);
        if (in == null) {
            throw new IllegalStateException("Explanation file not found on the classpath: " + RESOURCE);
        }
        return load(in, curriculum);
    }

    public LessonExplanations load(InputStream in, Curriculum curriculum) {
        Object yaml;
        try (in) {
            yaml = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<?, ?> root = map(yaml, "the explanation file");
        for (Object id : root.keySet()) {
            if (curriculum.lesson(String.valueOf(id)).isEmpty()) {
                throw error(id, "unknown lesson");
            }
        }
        Map<String, LessonExplanations.Versions> result = new HashMap<>();
        for (Lesson lesson : curriculum.lessons()) {
            if (!root.containsKey(lesson.id())) {
                throw error(lesson.id(), "the lesson has no explanation");
            }
            Map<?, ?> entry = map(root.get(lesson.id()), lesson.id());
            for (Object key : entry.keySet()) {
                if (!Set.of("rules", "vosotros", "table", "examples").contains(key)) {
                    throw error(lesson.id(), "unknown key " + key);
                }
            }
            result.put(lesson.id(), new LessonExplanations.Versions(
                    explanation(lesson, entry, true), explanation(lesson, entry, false)));
        }
        return new LessonExplanations(result);
    }

    private LessonExplanation explanation(Lesson lesson, Map<?, ?> entry, boolean castilian) {
        String id = lesson.id();
        List<MarkedText> rules = new ArrayList<>();
        for (Object rule : list(entry, "rules", id)) {
            MarkedText text = marked(rule, id);
            if (text.plain().toLowerCase(SPANISH).contains("vosotros")) {
                throw error(id, "rules must not mention vosotros; use the vosotros key: " + rule);
            }
            rules.add(text);
        }
        if (castilian && entry.containsKey("vosotros")) {
            rules.add(marked(entry.get("vosotros"), id));
        }

        List<String> verbs = list(entry, "table", id).stream().map(v -> text(v, id)).toList();
        for (String verb : verbs) {
            boolean known;
            try {
                known = engine.knows(verb);
            } catch (IllegalArgumentException e) {
                known = false;
            }
            if (!known) {
                throw error(id, "table verb " + verb + " is not in the verb catalog");
            }
        }
        List<LessonExplanation.Table> tables = lesson.grammar().stream()
                .map(target -> table(target, verbs, castilian)).toList();

        List<LessonExplanation.Example> examples = new ArrayList<>();
        for (Object raw : list(entry, "examples", id)) {
            Map<?, ?> example = map(raw, id);
            if (!example.keySet().equals(Set.of("es", "ro"))) {
                throw error(id, "an example needs exactly es and ro: " + example);
            }
            MarkedText spanish = marked(example.get("es"), id);
            if (spanish.highlights().isEmpty()) {
                throw error(id, "no verb form marked in example: " + spanish.plain());
            }
            boolean usesVosotros = false;
            for (String form : spanish.highlights()) {
                Set<Person> persons = personsOf(form, lesson);
                if (persons.isEmpty()) {
                    throw error(id, "\"" + form + "\" is not a form of the lesson's verbs and tenses");
                }
                usesVosotros |= persons.equals(EnumSet.of(Person.VOSOTROS));
            }
            if (castilian || !usesVosotros) {
                examples.add(new LessonExplanation.Example(spanish, text(example.get("ro"), id)));
            }
        }
        if (examples.size() < MIN_EXAMPLES) {
            throw error(id, "at least " + MIN_EXAMPLES + " examples are needed without vosotros");
        }
        return new LessonExplanation(rules, tables, examples);
    }

    private LessonExplanation.Table table(GrammarTarget target, List<String> verbs, boolean castilian) {
        List<LessonExplanation.Row> rows = target.persons().stream()
                .filter(p -> castilian || p != Person.VOSOTROS)
                .map(p -> new LessonExplanation.Row(p.label(), verbs.stream()
                        .map(v -> highlight(v, target.tense(), engine.form(v, target.tense(), p).text())).toList()))
                .toList();
        return new LessonExplanation.Table(target.tense().spanishName(), verbs, rows);
    }

    /**
     * Highlights the form of {@code haber} in compound tenses, otherwise what follows the infinitive's stem, or
     * the whole verb when it does not keep the stem.
     */
    static MarkedText highlight(String infinitive, Tense tense, String form) {
        int lastWord = form.lastIndexOf(' ') + 1;
        if (tense.isCompound()) {
            int haber = form.lastIndexOf(' ', lastWord - 2) + 1;
            return parts(form.substring(0, haber), form.substring(haber, lastWord - 1), form.substring(lastWord - 1));
        }
        String base = infinitive.endsWith("se") ? infinitive.substring(0, infinitive.length() - 2) : infinitive;
        String stem = base.substring(0, base.length() - 2);
        boolean keepsStem = stem.length() > 1 && form.startsWith(stem, lastWord);
        int start = keepsStem ? lastWord + stem.length() : lastWord;
        return parts(form.substring(0, start), form.substring(start), "");
    }

    private static MarkedText parts(String before, String highlighted, String after) {
        List<MarkedText.Part> parts = new ArrayList<>();
        if (!before.isEmpty()) {
            parts.add(new MarkedText.Part(before, false));
        }
        parts.add(new MarkedText.Part(highlighted, true));
        if (!after.isEmpty()) {
            parts.add(new MarkedText.Part(after, false));
        }
        return new MarkedText(parts);
    }

    private Set<Person> personsOf(String form, Lesson lesson) {
        String wanted = form.toLowerCase(SPANISH);
        Set<Person> persons = EnumSet.noneOf(Person.class);
        for (String verb : lesson.verbs()) {
            var paradigm = engine.paradigm(verb);
            for (GrammarTarget target : lesson.grammar()) {
                for (Person person : target.persons()) {
                    if (paradigm.form(target.tense(), person).texts().contains(wanted)) {
                        persons.add(person);
                    }
                }
            }
        }
        return persons;
    }

    private static MarkedText marked(Object value, String id) {
        try {
            return MarkedText.parse(text(value, id));
        } catch (IllegalArgumentException e) {
            throw error(id, e.getMessage());
        }
    }

    private static Map<?, ?> map(Object value, String where) {
        if (!(value instanceof Map<?, ?> m)) {
            throw error(where, "expected a map");
        }
        return m;
    }

    private static List<?> list(Map<?, ?> entry, String key, String id) {
        if (!(entry.get(key) instanceof List<?> list) || list.isEmpty()) {
            throw error(id, key + " must be a non-empty list");
        }
        return list;
    }

    private static String text(Object value, String id) {
        if (!(value instanceof String s) || s.isBlank()) {
            throw error(id, "expected non-empty text but found " + value);
        }
        return s.strip();
    }

    private static IllegalArgumentException error(Object where, String message) {
        return new IllegalArgumentException("Invalid explanation at " + where + ": " + message);
    }
}
