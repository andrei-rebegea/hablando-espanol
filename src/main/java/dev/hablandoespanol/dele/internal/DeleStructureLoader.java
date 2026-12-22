package dev.hablandoespanol.dele.internal;

import dev.hablandoespanol.dele.DeleExam;
import dev.hablandoespanol.dele.DeleLevel;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.dele.DeleTask;
import dev.hablandoespanol.dele.DeleTest;
import dev.hablandoespanol.dele.Provenance;
import dev.hablandoespanol.dele.Skill;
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
import java.util.Map;
import java.util.Set;

/**
 * Reads and validates {@code dele/dele-structure.yaml}. Every error names the entry it is about, so a broken
 * file fails startup (and the build) with a useful message.
 * <p>
 * Format: a {@code sources} map (key → title, url, official) and a {@code levels} map (B1, B2, C1 → source,
 * verified, pass, tests). Tests are keyed {@code P1}..{@code P4}, tasks {@code T1}..{@code Tn}. Every level,
 * test and task names a source key and states {@code verified}; {@code verified: true} needs an official
 * source.
 */
public final class DeleStructureLoader {

    private static final Set<String> SOURCE_KEYS = Set.of("title", "url", "official");
    private static final Set<String> LEVEL_KEYS = Set.of("source", "verified", "pass", "tests");
    private static final Set<String> PASS_KEYS = Set.of("total", "group-minimum");
    private static final Set<String> TEST_KEYS = Set.of("name", "skills", "primary-skill", "minutes",
            "preparation-minutes", "points", "group", "source", "verified", "tasks");
    private static final Set<String> TASK_KEYS = Set.of("type", "items", "description", "source", "verified");

    private record Source(String title, String url, boolean official) {
    }

    private DeleStructureLoader() {
    }

    public static DeleStructure loadResource(String resource) {
        try (InputStream in = DeleStructureLoader.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("DELE structure not found on the classpath: " + resource);
            }
            return load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static DeleStructure load(InputStream in) {
        Map<String, Object> root = map(new Yaml(new SafeConstructor(new LoaderOptions())).load(in), "the file");
        keys(root, Set.of("sources", "levels"), "the file");
        Map<String, Source> sources = new HashMap<>();
        map(require(root, "sources", "the file"), "sources").forEach((key, value) -> {
            String where = "source " + key;
            Map<String, Object> s = map(value, where);
            keys(s, SOURCE_KEYS, where);
            sources.put(key, new Source(text(s, "title", where), s.containsKey("url") ? text(s, "url", where) : "",
                    bool(s, "official", where)));
        });
        List<DeleExam> exams = new ArrayList<>();
        map(require(root, "levels", "the file"), "levels").forEach((key, value) -> {
            DeleLevel level;
            try {
                level = DeleLevel.valueOf(key);
            } catch (IllegalArgumentException e) {
                throw error("levels", "unknown level " + key);
            }
            exams.add(level(level, map(value, key), sources));
        });
        try {
            return new DeleStructure(exams);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid DELE structure: " + e.getMessage(), e);
        }
    }

    private static DeleExam level(DeleLevel level, Map<String, Object> m, Map<String, Source> sources) {
        String where = level.name();
        keys(m, LEVEL_KEYS, where);
        Provenance provenance = provenance(m, where, sources);
        Map<String, Object> pass = map(require(m, "pass", where), where + ".pass");
        keys(pass, PASS_KEYS, where + ".pass");
        int passTotal = integer(pass, "total", where + ".pass");
        int groupMinimum = integer(pass, "group-minimum", where + ".pass");

        List<DeleTest> tests = new ArrayList<>();
        int expected = 1;
        for (var e : map(require(m, "tests", where), where + ".tests").entrySet()) {
            if (!e.getKey().equals("P" + expected)) {
                throw error(where, "expected test P" + expected + " but found " + e.getKey());
            }
            tests.add(test(level, e.getKey(), map(e.getValue(), where + "." + e.getKey()), sources));
            expected++;
        }
        if (tests.size() != 4) {
            throw error(where, "a DELE exam has four tests, found " + tests.size());
        }
        int points = tests.stream().mapToInt(DeleTest::points).sum();
        if (points != 100) {
            throw error(where, "the test points add up to " + points + ", not 100");
        }
        for (int group = 1; group <= 2; group++) {
            int g = group;
            int groupPoints = tests.stream().filter(t -> t.group() == g).mapToInt(DeleTest::points).sum();
            if (groupPoints == 0) {
                throw error(where, "grading group " + group + " has no test");
            }
            if (groupMinimum > groupPoints) {
                throw error(where, "group minimum " + groupMinimum + " exceeds the " + groupPoints
                        + " points of group " + group);
            }
        }
        if (passTotal <= 0 || passTotal > 100) {
            throw error(where, "the pass total must be between 1 and 100");
        }
        return new DeleExam(level, passTotal, groupMinimum, tests, provenance);
    }

    private static DeleTest test(DeleLevel level, String id, Map<String, Object> m, Map<String, Source> sources) {
        String where = level + "." + id;
        keys(m, TEST_KEYS, where);
        Provenance provenance = provenance(m, where, sources);
        Object rawSkills = require(m, "skills", where);
        if (!(rawSkills instanceof List<?> list) || list.isEmpty()) {
            throw error(where, "skills must be a non-empty list");
        }
        Set<Skill> skills = EnumSet.noneOf(Skill.class);
        for (Object s : list) {
            skills.add(skill(String.valueOf(s), where));
        }
        Skill primary;
        if (m.containsKey("primary-skill")) {
            primary = skill(text(m, "primary-skill", where), where);
            if (!skills.contains(primary)) {
                throw error(where, "the primary skill " + primary.key() + " is not one of its skills");
            }
        } else if (skills.size() == 1) {
            primary = skills.iterator().next();
        } else {
            throw error(where, "a test with several skills needs a primary-skill");
        }
        int group = integer(m, "group", where);
        if (group != 1 && group != 2) {
            throw error(where, "group must be 1 or 2");
        }
        int minutes = positive(m, "minutes", where);
        int preparation = m.containsKey("preparation-minutes") ? integer(m, "preparation-minutes", where) : 0;
        int points = positive(m, "points", where);

        List<DeleTask> tasks = new ArrayList<>();
        int expected = 1;
        for (var e : map(require(m, "tasks", where), where + ".tasks").entrySet()) {
            if (!e.getKey().equals("T" + expected)) {
                throw error(where, "expected task T" + expected + " but found " + e.getKey());
            }
            String taskId = where + "." + e.getKey();
            tasks.add(task(taskId, expected, map(e.getValue(), taskId), sources));
            expected++;
        }
        if (tasks.isEmpty()) {
            throw error(where, "a test needs at least one task");
        }
        return new DeleTest(id, text(m, "name", where), skills, primary, minutes, preparation, points, group,
                tasks, provenance);
    }

    private static DeleTask task(String id, int number, Map<String, Object> m, Map<String, Source> sources) {
        keys(m, TASK_KEYS, id);
        int items = m.containsKey("items") ? integer(m, "items", id) : 0;
        if (items < 0) {
            throw error(id, "items must not be negative");
        }
        return new DeleTask(id, number, text(m, "type", id), items, text(m, "description", id),
                provenance(m, id, sources));
    }

    private static Provenance provenance(Map<String, Object> m, String where, Map<String, Source> sources) {
        String key = text(m, "source", where);
        Source source = sources.get(key);
        if (source == null) {
            throw error(where, "unknown source " + key);
        }
        boolean verified = bool(m, "verified", where);
        if (verified && !source.official()) {
            throw error(where, "verified: true needs an official source, but " + key + " is not official");
        }
        return new Provenance(source.title(), source.url(), verified);
    }

    private static Skill skill(String key, String where) {
        try {
            return Skill.fromKey(key);
        } catch (IllegalArgumentException e) {
            throw error(where, e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value, String where) {
        if (!(value instanceof Map<?, ?> m)) {
            throw error(where, "expected a map");
        }
        for (Object k : m.keySet()) {
            if (!(k instanceof String)) {
                throw error(where, "keys must be text, found " + k);
            }
        }
        return (Map<String, Object>) m;
    }

    private static void keys(Map<String, Object> m, Set<String> allowed, String where) {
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
        Object v = require(m, key, where);
        if (!(v instanceof String s) || s.isBlank()) {
            throw error(where, key + " must be non-empty text");
        }
        return s.strip();
    }

    private static int integer(Map<String, Object> m, String key, String where) {
        if (!(require(m, key, where) instanceof Integer i)) {
            throw error(where, key + " must be a whole number");
        }
        return i;
    }

    private static int positive(Map<String, Object> m, String key, String where) {
        int i = integer(m, key, where);
        if (i <= 0) {
            throw error(where, key + " must be positive");
        }
        return i;
    }

    private static boolean bool(Map<String, Object> m, String key, String where) {
        if (!(require(m, key, where) instanceof Boolean b)) {
            throw error(where, key + " must be true or false");
        }
        return b;
    }

    private static IllegalArgumentException error(String where, String message) {
        return new IllegalArgumentException("Invalid DELE structure at " + where + ": " + message);
    }
}
