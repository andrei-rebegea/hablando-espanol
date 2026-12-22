package dev.hablandoespanol.curriculum.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Mood;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.GrammarTarget;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.dele.Skill;
import dev.hablandoespanol.profile.CefrLevel;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads and validates the lesson file and the tense cue table. Every error names the lesson (and the verb, tense
 * or task) it is about, so a broken file fails startup and the build with a useful message.
 * <p>
 * Lesson file format: {@code defaults} (minutes, skill, dele) and {@code levels}, a map from level to an ordered
 * list of lessons ({@code id}, {@code title}, {@code grammar}: list of {@code tense} + {@code persons},
 * {@code verbs}, optional {@code skill}, {@code dele}, {@code minutes}). Persons are {@code all} or a list of
 * {@code yo, tu, el, nosotros, vosotros, ellos}; {@code all} leaves out {@code yo} for the imperative.
 * <p>
 * Cue file format: a map from tense (lower-case enum name) to a list of Spanish cues.
 */
public final class CurriculumLoader {

    public static final String LESSONS_RESOURCE = "curriculum/a2-b1.yaml";
    public static final String CUES_RESOURCE = "curriculum/tense-cues.yaml";

    private static final Set<String> LESSON_KEYS = Set.of("id", "title", "grammar", "verbs", "skill", "dele",
            "minutes");
    private static final Set<String> DEFAULT_KEYS = Set.of("minutes", "skill", "dele");
    private static final Map<String, Person> PERSONS = Map.of("yo", Person.YO, "tu", Person.TU, "el", Person.EL,
            "nosotros", Person.NOSOTROS, "vosotros", Person.VOSOTROS, "ellos", Person.ELLOS);

    private final ConjugationEngine engine;
    private final DeleStructure dele;

    public CurriculumLoader(ConjugationEngine engine, DeleStructure dele) {
        this.engine = engine;
        this.dele = dele;
    }

    public Curriculum loadDefault() {
        return load(resource(LESSONS_RESOURCE), resource(CUES_RESOURCE));
    }

    public Curriculum load(InputStream lessons, InputStream cues) {
        Map<Tense, List<String>> cueTable = cues(cues);
        List<Lesson> list = lessons(lessons);
        for (Lesson lesson : list) {
            for (Tense tense : lesson.tenses()) {
                if (cueTable.getOrDefault(tense, List.of()).isEmpty()) {
                    throw error(lesson.id(), "no cues for tense " + key(tense) + " in " + CUES_RESOURCE);
                }
            }
        }
        return new Curriculum(list, cueTable);
    }

    private List<Lesson> lessons(InputStream in) {
        Map<String, Object> root = map(yaml(in), "the lesson file");
        unknownKeys(root, Set.of("defaults", "levels"), "the lesson file");
        Map<String, Object> defaults = root.containsKey("defaults") ? map(root.get("defaults"), "defaults")
                : Map.of();
        unknownKeys(defaults, DEFAULT_KEYS, "defaults");

        List<Lesson> lessons = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        CefrLevel previous = null;
        for (var level : map(require(root, "levels", "the lesson file"), "levels").entrySet()) {
            CefrLevel cefr = parseLevel(level.getKey());
            if (previous != null && !cefr.isAbove(previous)) {
                throw error("levels", "level " + cefr + " must come after " + previous);
            }
            previous = cefr;
            if (!(level.getValue() instanceof List<?> entries) || entries.isEmpty()) {
                throw error(cefr.name(), "expected a non-empty list of lessons");
            }
            for (Object entry : entries) {
                Lesson lesson = lesson(map(entry, cefr + " lesson"), cefr, lessons.size() + 1, defaults);
                if (!ids.add(lesson.id())) {
                    throw error(lesson.id(), "duplicate lesson id");
                }
                lessons.add(lesson);
            }
        }
        return lessons;
    }

    private Lesson lesson(Map<String, Object> m, CefrLevel level, int position, Map<String, Object> defaults) {
        String id = text(m, "id", level + " lesson " + position);
        unknownKeys(m, LESSON_KEYS, id);
        String title = text(m, "title", id);
        int minutes = (Integer) value(m, defaults, "minutes", id, Integer.class);
        Skill skill;
        try {
            skill = Skill.fromKey((String) value(m, defaults, "skill", id, String.class));
        } catch (IllegalArgumentException e) {
            throw error(id, e.getMessage());
        }
        List<String> deleTasks = strings(m.containsKey("dele") ? m.get("dele") : defaults.getOrDefault("dele",
                List.of()), id, "dele");
        for (String task : deleTasks) {
            if (dele.findTask(task).isEmpty()) {
                throw error(id, "unknown DELE task " + task);
            }
        }
        List<String> verbs = strings(require(m, "verbs", id), id, "verbs");
        if (verbs.isEmpty()) {
            throw error(id, "a lesson needs at least one verb");
        }
        for (String verb : verbs) {
            boolean known;
            try {
                known = engine.knows(verb);
            } catch (IllegalArgumentException e) {
                known = false;
            }
            if (!known) {
                throw error(id, "verb " + verb + " is not in the verb catalog");
            }
        }
        if (!(require(m, "grammar", id) instanceof List<?> rawGrammar) || rawGrammar.isEmpty()) {
            throw error(id, "grammar must be a non-empty list");
        }
        List<GrammarTarget> grammar = new ArrayList<>();
        for (Object g : rawGrammar) {
            grammar.add(target(map(g, id + " grammar"), id));
        }
        for (GrammarTarget target : grammar) {
            List<Person> persons = target.persons();
            if ((persons.contains(Person.NOSOTROS) || persons.contains(Person.ELLOS))
                    && !persons.contains(Person.VOSOTROS)) {
                throw error(id, "persons of " + key(target.tense()) + " include plural persons but not vosotros");
            }
            for (String verb : verbs) {
                for (Person person : persons) {
                    if (!engine.form(verb, target.tense(), person).exists()) {
                        throw error(id, "verb " + verb + " has no " + key(target.tense()) + " form for "
                                + person.label());
                    }
                }
            }
        }
        return new Lesson(id, position, level, title, minutes, grammar, verbs, skill, deleTasks);
    }

    private static GrammarTarget target(Map<String, Object> m, String id) {
        unknownKeys(m, Set.of("tense", "persons"), id + " grammar");
        Tense tense = parseTense(text(m, "tense", id), id);
        Object raw = require(m, "persons", id);
        List<Person> persons = new ArrayList<>();
        if ("all".equals(raw)) {
            for (Person p : Person.values()) {
                if (!(tense.mood() == Mood.IMPERATIVE && p == Person.YO)) {
                    persons.add(p);
                }
            }
        } else {
            for (String s : strings(raw, id, "persons")) {
                Person p = PERSONS.get(s);
                if (p == null) {
                    throw error(id, "unknown person " + s);
                }
                if (persons.contains(p)) {
                    throw error(id, "person " + s + " listed twice");
                }
                persons.add(p);
            }
        }
        if (persons.isEmpty()) {
            throw error(id, "persons must not be empty");
        }
        return new GrammarTarget(tense, persons);
    }

    private static Map<Tense, List<String>> cues(InputStream in) {
        Map<Tense, List<String>> table = new EnumMap<>(Tense.class);
        map(yaml(in), "the cue file").forEach((key, value) -> {
            List<String> cues = strings(value, "cues", key);
            if (cues.isEmpty() || cues.stream().anyMatch(String::isBlank)) {
                throw error("cues", "tense " + key + " needs non-empty cues");
            }
            table.put(parseTense(key, "cues"), cues);
        });
        return table;
    }

    private static Tense parseTense(String key, String where) {
        try {
            return Tense.valueOf(key.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw error(where, "unknown tense " + key);
        }
    }

    private static String key(Tense tense) {
        return tense.name().toLowerCase(Locale.ROOT);
    }

    private static CefrLevel parseLevel(String key) {
        try {
            return CefrLevel.valueOf(key);
        } catch (IllegalArgumentException e) {
            throw error("levels", "unknown level " + key);
        }
    }

    private static InputStream resource(String name) {
        InputStream in = CurriculumLoader.class.getClassLoader().getResourceAsStream(name);
        if (in == null) {
            throw new IllegalStateException("Curriculum file not found on the classpath: " + name);
        }
        return in;
    }

    private static Object yaml(InputStream in) {
        try (in) {
            return new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Object value(Map<String, Object> m, Map<String, Object> defaults, String key, String id,
                                Class<?> type) {
        Object v = m.containsKey(key) ? m.get(key) : defaults.get(key);
        if (v == null) {
            throw error(id, "missing " + key + " (and no default)");
        }
        if (!type.isInstance(v)) {
            throw error(id, key + " has the wrong type");
        }
        return v;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value, String where) {
        if (!(value instanceof Map<?, ?> m) || m.keySet().stream().anyMatch(k -> !(k instanceof String))) {
            throw error(where, "expected a map with text keys");
        }
        return (Map<String, Object>) m;
    }

    private static List<String> strings(Object value, String where, String what) {
        if (!(value instanceof List<?> list) || list.stream().anyMatch(v -> !(v instanceof String))) {
            throw error(where, what + " must be a list of text");
        }
        return list.stream().map(v -> ((String) v).strip()).toList();
    }

    private static void unknownKeys(Map<String, Object> m, Set<String> allowed, String where) {
        for (String k : m.keySet()) {
            if (!allowed.contains(k)) {
                throw error(where, "unknown key " + k);
            }
        }
    }

    private static Object require(Map<String, Object> m, String key, String where) {
        Object v = m.get(key);
        if (v == null) {
            throw error(where, "missing " + key);
        }
        return v;
    }

    private static String text(Map<String, Object> m, String key, String where) {
        if (!(require(m, key, where) instanceof String s) || s.isBlank()) {
            throw error(where, key + " must be non-empty text");
        }
        return s.strip();
    }

    private static IllegalArgumentException error(String where, String message) {
        return new IllegalArgumentException("Invalid curriculum at " + where + ": " + message);
    }
}
