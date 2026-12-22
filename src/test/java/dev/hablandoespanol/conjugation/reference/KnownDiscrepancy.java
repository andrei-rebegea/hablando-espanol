package dev.hablandoespanol.conjugation.reference;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * An accepted, reviewed difference between the engine and the reference.
 *
 * @param key       the form
 * @param reference what the reference says
 * @param engine    what the engine produces
 * @param reason    why the difference is accepted
 */
public record KnownDiscrepancy(FormKey key, String reference, String engine, String reason) {

    public static final Path DEFAULT_FILE = Path.of("src/test/resources/reference/known-discrepancies.yaml");

    public KnownDiscrepancy {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(engine, "engine");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(key + ": every known discrepancy needs a reason");
        }
    }

    public static List<KnownDiscrepancy> load(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            return load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static List<KnownDiscrepancy> load(InputStream in) {
        Object root = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
        if (root == null) {
            return List.of();
        }
        if (!(root instanceof List<?> list)) {
            throw new IllegalArgumentException("Known discrepancies must be a YAML list");
        }
        List<KnownDiscrepancy> result = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> m)) {
                throw new IllegalArgumentException("Each known discrepancy must be a map");
            }
            result.add(new KnownDiscrepancy(
                    FormKey.parse(String.valueOf(m.get("form"))),
                    String.valueOf(m.get("reference")),
                    String.valueOf(m.get("engine")),
                    m.get("reason") == null ? null : String.valueOf(m.get("reason"))));
        }
        return result;
    }
}
