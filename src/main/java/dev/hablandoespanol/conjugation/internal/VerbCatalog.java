package dev.hablandoespanol.conjugation.internal;

import dev.hablandoespanol.conjugation.Tense;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The verb catalog: every verb the engine knows, with its irregularities. Immutable once loaded.
 * <p>
 * Format (YAML): a map from infinitive to attributes; see {@code conjugation/verbs.yaml}.
 */
public final class VerbCatalog {

    public static final String DEFAULT_RESOURCE = "conjugation/verbs.yaml";

    private static final Set<String> KNOWN_KEYS = Set.of("model", "stem", "class", "accent", "yo",
            "subjunctive", "preterite", "imperfect", "future", "participle", "gerund", "imperative", "forms");

    private final Map<String, VerbEntry> entries;

    private VerbCatalog(Map<String, VerbEntry> entries) {
        this.entries = Map.copyOf(entries);
    }

    public static VerbCatalog loadDefault() {
        try (InputStream in = VerbCatalog.class.getClassLoader().getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Verb catalog not found on the classpath: " + DEFAULT_RESOURCE);
            }
            return load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static VerbCatalog load(InputStream in) {
        Object root = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
        if (!(root instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("The verb catalog must be a map from infinitive to attributes");
        }
        Map<String, VerbEntry> entries = new LinkedHashMap<>();
        for (var e : map.entrySet()) {
            String infinitive = String.valueOf(e.getKey());
            entries.put(infinitive, parseEntry(infinitive, e.getValue()));
        }
        var catalog = new VerbCatalog(entries);
        catalog.checkModels();
        return catalog;
    }

    public Optional<VerbEntry> find(String infinitive) {
        return Optional.ofNullable(entries.get(infinitive));
    }

    public boolean contains(String infinitive) {
        return entries.containsKey(infinitive);
    }

    public Set<String> infinitives() {
        return entries.keySet();
    }

    public int size() {
        return entries.size();
    }

    private void checkModels() {
        for (VerbEntry entry : entries.values()) {
            if (entry.model() != null) {
                VerbEntry model = entries.get(entry.model());
                if (model == null) {
                    throw new IllegalArgumentException(
                            entry.infinitive() + ": model '" + entry.model() + "' is not in the catalog");
                }
                if (model.model() != null) {
                    throw new IllegalArgumentException(
                            entry.infinitive() + ": model '" + entry.model() + "' must not have a model itself");
                }
            }
        }
    }

    private static VerbEntry parseEntry(String infinitive, Object value) {
        if (value == null) {
            return VerbEntry.regular(infinitive);
        }
        if (!(value instanceof Map<?, ?> attributes)) {
            throw new IllegalArgumentException(infinitive + ": attributes must be a map");
        }
        for (Object key : attributes.keySet()) {
            if (!KNOWN_KEYS.contains(String.valueOf(key))) {
                throw new IllegalArgumentException(infinitive + ": unknown attribute '" + key + "'");
            }
        }
        String stem = string(attributes, "stem");
        String verbClass = string(attributes, "class");
        Object accent = attributes.get("accent");
        return new VerbEntry(
                infinitive,
                string(attributes, "model"),
                stem == null ? null : StemChange.parse(stem),
                verbClass == null ? null : VerbEntry.VerbClass.valueOf(verbClass.toUpperCase(Locale.ROOT)),
                Boolean.TRUE.equals(accent),
                string(attributes, "yo"),
                string(attributes, "subjunctive"),
                string(attributes, "preterite"),
                string(attributes, "imperfect"),
                string(attributes, "future"),
                string(attributes, "participle"),
                string(attributes, "gerund"),
                string(attributes, "imperative"),
                forms(infinitive, attributes.get("forms")));
    }

    private static String string(Map<?, ?> attributes, String key) {
        Object v = attributes.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private static Map<Tense, List<String>> forms(String infinitive, Object value) {
        if (value == null) {
            return Map.of();
        }
        if (!(value instanceof Map<?, ?> byTense)) {
            throw new IllegalArgumentException(infinitive + ": forms must be a map from tense to a list");
        }
        Map<Tense, List<String>> result = new EnumMap<>(Tense.class);
        for (var e : byTense.entrySet()) {
            Tense tense = Tense.valueOf(String.valueOf(e.getKey()).toUpperCase(Locale.ROOT));
            if (!(e.getValue() instanceof List<?> list) || list.size() != 6) {
                throw new IllegalArgumentException(infinitive + ": forms." + e.getKey() + " must list 6 forms");
            }
            List<String> forms = new ArrayList<>(6);
            for (Object form : list) {
                forms.add(form == null ? null : String.valueOf(form));
            }
            result.put(tense, java.util.Collections.unmodifiableList(forms));
        }
        return result;
    }
}
