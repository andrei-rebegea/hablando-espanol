package dev.hablandoespanol.conjugation.reference;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.conjugation.VariantKind;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Reads the Jehle verb database (miko3k/verbos JSON format) and maps it to the engine's tenses and persons.
 * <p>
 * Ignored: the pretérito anterior and the future subjunctive (not supported by the engine), the English
 * translations, and {@code haber.json}, which describes impersonal {@code hay} (the auxiliary is compared
 * through {@code haber_verboaux.json}). In {@code haber_verboaux.json} the compound-tense slots repeat the
 * auxiliary's simple forms ({@code he} instead of {@code he habido}), so its compound tenses are not compared.
 * Usage notes in parentheses are removed from forms ({@code "hubiese (de hablar)" -> "hubiese"}).
 */
public final class JehleReference {

    public static final Path DEFAULT_DIRECTORY = Path.of("src/test/resources/reference/jehle");

    private static final Set<String> IGNORED_FILES = Set.of("haber.json");

    /** File whose compound-tense slots are not real compound forms. */
    private static final String AUXILIARY_FILE = "haber_verboaux.json";

    /** Reference key, tense, variant. */
    private record TenseMapping(String mood, String key, Tense tense, VariantKind kind) {
    }

    private static final List<TenseMapping> TENSES = List.of(
            new TenseMapping("indicativo", "presente", Tense.PRESENT_INDICATIVE, VariantKind.STANDARD),
            new TenseMapping("indicativo", "preterito", Tense.PRETERITE, VariantKind.STANDARD),
            new TenseMapping("indicativo", "imperfecto", Tense.IMPERFECT, VariantKind.STANDARD),
            new TenseMapping("indicativo", "futuro", Tense.FUTURE, VariantKind.STANDARD),
            new TenseMapping("indicativo", "condicional", Tense.CONDITIONAL, VariantKind.STANDARD),
            new TenseMapping("indicativo", "presentePerfecto", Tense.PRESENT_PERFECT, VariantKind.STANDARD),
            new TenseMapping("indicativo", "pluscuamperfecto", Tense.PLUPERFECT, VariantKind.STANDARD),
            new TenseMapping("indicativo", "futuroPerfecto", Tense.FUTURE_PERFECT, VariantKind.STANDARD),
            new TenseMapping("indicativo", "condicionalPerfecto", Tense.CONDITIONAL_PERFECT, VariantKind.STANDARD),
            new TenseMapping("subjuntivo", "presente", Tense.PRESENT_SUBJUNCTIVE, VariantKind.STANDARD),
            new TenseMapping("subjuntivo", "imperfecto", Tense.IMPERFECT_SUBJUNCTIVE, VariantKind.RA),
            new TenseMapping("subjuntivo", "imperfectoAlt", Tense.IMPERFECT_SUBJUNCTIVE, VariantKind.SE),
            new TenseMapping("subjuntivo", "presentePerfecto", Tense.PRESENT_PERFECT_SUBJUNCTIVE,
                    VariantKind.STANDARD),
            new TenseMapping("subjuntivo", "pluscuamperfecto", Tense.PLUPERFECT_SUBJUNCTIVE, VariantKind.RA),
            new TenseMapping("subjuntivo", "pluscuamperfectoAlt", Tense.PLUPERFECT_SUBJUNCTIVE, VariantKind.SE),
            new TenseMapping(null, "afirmativo", Tense.IMPERATIVE_AFFIRMATIVE, VariantKind.STANDARD),
            new TenseMapping(null, "negativo", Tense.IMPERATIVE_NEGATIVE, VariantKind.STANDARD));

    private static final Map<String, Person> PERSONS = Map.of(
            "yo", Person.YO, "tu", Person.TU, "ud", Person.EL,
            "nosotros", Person.NOSOTROS, "vosotros", Person.VOSOTROS, "uds", Person.ELLOS);

    private JehleReference() {
    }

    /** Slot name of a finite form in a {@link FormKey}. */
    public static String slot(Tense tense, Person person, VariantKind kind) {
        return tense + "|" + person + "|" + kind;
    }

    /** All reference forms, by verb and then by slot, in a stable order. */
    public static Map<String, Map<String, String>> load(Path directory) {
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Map<String, String>> result = new TreeMap<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                if (IGNORED_FILES.contains(file.getFileName().toString())) {
                    continue;
                }
                JsonNode verb = mapper.readTree(file.toFile());
                String infinitive = infinitive(verb.get("infinitivo").asString());
                boolean compareCompounds = !file.getFileName().toString().equals(AUXILIARY_FILE);
                result.put(infinitive, forms(verb, compareCompounds));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return result;
    }

    /**
     * Removes the usage notes some entries carry: {@code "burlarse (de alguien/algo)" -> "burlarse"},
     * {@code "mudar(se)" -> "mudar"}.
     */
    static String infinitive(String raw) {
        int paren = raw.indexOf('(');
        return (paren < 0 ? raw : raw.substring(0, paren)).strip();
    }

    private static Map<String, String> forms(JsonNode verb, boolean compareCompounds) {
        Map<String, String> forms = new LinkedHashMap<>();
        for (TenseMapping m : TENSES) {
            if (!compareCompounds && m.tense().isCompound()) {
                continue;
            }
            JsonNode node = m.mood() == null ? verb.get(m.key()) : verb.path(m.mood()).get(m.key());
            if (node == null) {
                continue;
            }
            for (var person : PERSONS.entrySet()) {
                JsonNode form = node.get(person.getKey());
                if (form != null && !form.asString().isBlank()) {
                    forms.put(slot(m.tense(), person.getValue(), m.kind()), withoutNotes(form.asString()));
                }
            }
        }
        put(forms, "GERUND", verb.get("gerundio"));
        put(forms, "PARTICIPLE", verb.get("participioPasado"));
        return forms;
    }

    private static String withoutNotes(String form) {
        return form.replaceAll("\\s*\\([^)]*\\)", "").strip();
    }

    private static void put(Map<String, String> forms, String slot, JsonNode node) {
        if (node != null && !node.asString().isBlank()) {
            forms.put(slot, node.asString().strip());
        }
    }
}
