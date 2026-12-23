package dev.hablandoespanol.curriculum.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.GrammarTarget;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.Sentence;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Reads and validates the drill sentences. The format is described at the top of {@code sentences-a2.yaml}. */
public final class SentenceLoader {

    public static final List<String> RESOURCES = List.of("curriculum/sentences-a2.yaml",
            "curriculum/sentences-b1.yaml");

    /** The size of a drill: every learner must get that many different sentences. */
    static final int MIN_WITHOUT_VOSOTROS = 15;

    private static final Locale SPANISH = Locale.of("es");
    private static final Map<String, Tense> TENSES = Map.of(
            "presente", Tense.PRESENT_INDICATIVE,
            "perfecto", Tense.PRESENT_PERFECT,
            "indefinido", Tense.PRETERITE,
            "imperfecto", Tense.IMPERFECT,
            "pluscuamperfecto", Tense.PLUPERFECT,
            "futuro", Tense.FUTURE,
            "condicional", Tense.CONDITIONAL,
            "subjuntivo", Tense.PRESENT_SUBJUNCTIVE,
            "afirmativo", Tense.IMPERATIVE_AFFIRMATIVE,
            "negativo", Tense.IMPERATIVE_NEGATIVE);
    /** Words that cannot be separated from the verb by the pronoun shown before the blank. */
    private static final Set<String> CLITICS = Set.of("no", "me", "te", "se", "nos", "os", "lo", "la", "los", "las",
            "le", "les");

    private final ConjugationEngine engine;

    public SentenceLoader(ConjugationEngine engine) {
        this.engine = engine;
    }

    public LessonSentences loadDefault(Curriculum curriculum) {
        List<InputStream> files = new ArrayList<>();
        for (String name : RESOURCES) {
            InputStream in = SentenceLoader.class.getClassLoader().getResourceAsStream(name);
            if (in == null) {
                throw new IllegalStateException("Sentence file not found on the classpath: " + name);
            }
            files.add(in);
        }
        return load(files, curriculum);
    }

    public LessonSentences load(List<InputStream> files, Curriculum curriculum) {
        Map<String, LessonSentences.Themed> result = new HashMap<>();
        for (InputStream file : files) {
            for (var entry : map(yaml(file), "the sentence file").entrySet()) {
                String id = String.valueOf(entry.getKey());
                Lesson lesson = curriculum.lesson(id).orElseThrow(() -> error(id, "unknown lesson"));
                if (result.put(id, themed(lesson, map(entry.getValue(), id))) != null) {
                    throw error(id, "the lesson appears twice");
                }
            }
        }
        for (Lesson lesson : curriculum.lessons()) {
            if (!result.containsKey(lesson.id())) {
                throw error(lesson.id(), "the lesson has no sentences");
            }
        }
        return new LessonSentences(result);
    }

    private LessonSentences.Themed themed(Lesson lesson, Map<?, ?> entry) {
        String id = lesson.id();
        if (!entry.keySet().equals(Set.of("theme", "sentences"))
                || !(entry.get("theme") instanceof String theme) || theme.isBlank()
                || !(entry.get("sentences") instanceof String text)) {
            throw error(id, "expected exactly a theme and a text block of sentences");
        }
        List<Sentence> sentences = text.lines().filter(l -> !l.isBlank()).map(l -> sentence(lesson, l)).toList();

        Set<String> seen = new HashSet<>();
        for (Sentence s : sentences) {
            if (!seen.add(s.before() + "_" + s.after())) {
                throw error(id, "repeated sentence: " + s.before() + "_" + s.after());
            }
        }
        List<Sentence> withoutVosotros = sentences.stream().filter(s -> s.person() != Person.VOSOTROS).toList();
        if (withoutVosotros.size() < MIN_WITHOUT_VOSOTROS) {
            throw error(id, "only " + withoutVosotros.size() + " sentences without vosotros, "
                    + MIN_WITHOUT_VOSOTROS + " are needed");
        }
        for (String verb : lesson.verbs()) {
            if (withoutVosotros.stream().noneMatch(s -> s.verb().equals(verb))) {
                throw error(id, "no sentence without vosotros for the verb " + verb);
            }
        }
        for (GrammarTarget target : lesson.grammar()) {
            for (Person person : target.persons()) {
                if (sentences.stream().noneMatch(s -> s.person() == person)) {
                    throw error(id, "no sentence for the person " + person.label());
                }
            }
            if (withoutVosotros.stream().noneMatch(s -> s.tense() == target.tense())) {
                throw error(id, "no sentence without vosotros for " + target.tense().spanishName());
            }
        }
        return new LessonSentences.Themed(theme.strip(), sentences);
    }

    private Sentence sentence(Lesson lesson, String line) {
        String id = lesson.id();
        String[] fields = line.split("\\|", -1);
        if (fields.length != 3 || Arrays.stream(fields).anyMatch(String::isBlank)) {
            throw error(id, "expected 'person verb [tense] | Spanish | Romanian': " + line);
        }
        String[] head = fields[0].strip().split("\\s+");
        if (head.length < 2 || head.length > 3) {
            throw error(id, "expected 'person verb [tense]': " + line);
        }
        boolean marked = head[0].endsWith("+");
        Person person = CurriculumLoader.PERSONS.get(marked ? head[0].substring(0, head[0].length() - 1) : head[0]);
        if (person == null) {
            throw error(id, "unknown person " + head[0]);
        }
        String verb = head[1];
        if (!lesson.verbs().contains(verb)) {
            throw error(id, "the verb " + verb + " is not in the lesson");
        }
        if (head.length == 2 && lesson.grammar().size() > 1) {
            throw error(id, "the lesson has several tenses, so the tense is needed: " + line);
        }
        Tense tense = head.length == 3 ? TENSES.get(head[2]) : lesson.tenses().getFirst();
        if (lesson.grammar().stream().noneMatch(t -> t.tense() == tense && t.persons().contains(person))) {
            throw error(id, "tense or person not in the lesson: " + line);
        }

        String[] parts = fields[1].strip().split("_", -1);
        if (parts.length != 2) {
            throw error(id, "a sentence needs exactly one blank: " + line);
        }
        List<String> words = Arrays.asList((parts[0] + " " + parts[1]).toLowerCase(SPANISH).split("[^\\p{L}]+"));
        boolean namesSubject = marked || Arrays.stream(person.label().split("/")).anyMatch(words::contains);
        List<String> before = Arrays.asList(parts[0].toLowerCase(SPANISH).split("[^\\p{L}]+"));
        if (!namesSubject && !before.isEmpty() && CLITICS.contains(before.getLast())) {
            throw error(id, "\"" + before.getLast() + "\" must not come right before the blank: " + line);
        }
        if (person != Person.VOSOTROS && words.stream().anyMatch(w -> w.equals("vosotros") || w.startsWith("vuestr"))) {
            throw error(id, "only vosotros sentences may mention vosotros: " + line);
        }
        if (!engine.form(verb, tense, person).exists()) {
            throw error(id, "the form does not exist: " + line);
        }
        return new Sentence(verb, tense, person, parts[0], parts[1], fields[2].strip(), namesSubject);
    }

    private static Object yaml(InputStream in) {
        try (in) {
            return new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<?, ?> map(Object value, String where) {
        if (!(value instanceof Map<?, ?> m)) {
            throw error(where, "expected a map");
        }
        return m;
    }

    private static IllegalArgumentException error(String where, String message) {
        return new IllegalArgumentException("Invalid sentences at " + where + ": " + message);
    }
}
