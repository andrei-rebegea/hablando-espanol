package dev.hablandoespanol.benchmark;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Runs the benchmark against local models. Only on request, because it needs Ollama and takes long:
 * <pre>
 * mvn test -Dtest=CorrectionBenchmarkTest -Dbenchmark.models="gemma4:e2b,qwen4:35b-a3b@high"
 * </pre>
 * {@code @low} or {@code @high} after a model sets the thinking level (off by default), {@code @high-free} also stops
 * forcing the JSON format, {@code -Dbenchmark.runs=3}
 * repeats every sentence, and {@code -Dbenchmark.limit=5} asks only the first sentences. Existing answers are kept,
 * so an interrupted run continues where it stopped. {@code -Dbenchmark.instructions=3} chooses the instructions,
 * {@code -Dbenchmark.set=corrections-new} the sentences, and a run stops when its answers have taken more than
 * {@code -Dbenchmark.minutes} (5 by default), because a slower model is not a candidate.
 */
class CorrectionBenchmarkTest {

    static final Path RESULTS = Path.of("src/test/resources/benchmark/results");

    @Test
    @EnabledIfSystemProperty(named = "benchmark.models", matches = ".+")
    void run() throws IOException {
        String name = System.getProperty("benchmark.set", "corrections");
        String version = System.getProperty("benchmark.instructions", "2");
        double maxSeconds = 60 * Double.parseDouble(System.getProperty("benchmark.minutes", "5"));
        TestSet set = TestSet.load(name);
        String url = System.getProperty("benchmark.url", "http://localhost:11434");
        Path results = Path.of(System.getProperty("benchmark.results", RESULTS.toString()));
        if (!name.equals("corrections")) {
            results = results.resolve(name);
        }
        int runs = Integer.getInteger("benchmark.runs", 1);
        int limit = Integer.getInteger("benchmark.limit", Integer.MAX_VALUE);
        for (String spec : System.getProperty("benchmark.models").split(",")) {
            String[] p = spec.strip().split("@");
            run(set, new OllamaCorrector(url, p[0], p.length > 1 ? p[1] : "off", version),
                    results.resolve(spec.strip().replaceAll("[^A-Za-z0-9.]+", "-") + (version.equals("2") ? "" : "-v" + version) + ".jsonl"), runs, limit, maxSeconds);
        }
        List<ModelRun> all = ModelRun.readAll(results);
        Files.writeString(results.resolve("report.md"), new Report(set).markdown(all));
    }

    static void run(TestSet set, OllamaCorrector corrector, Path file, int runs, int limit,
                    double maxSeconds) {
        String since = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        corrector.unload();
        corrector.correct("warm-up", 0, "Hola, me llamo Ana.");   // loads the model; not measured
        if (!Files.exists(file)) {
            ModelRun.create(file, corrector.setup(since));
        }
        Set<String> done = new HashSet<>();
        double seconds = 0;
        for (Answer a : ModelRun.read(file).answers()) {
            done.add(a.id() + "#" + a.run());
            seconds += a.seconds();
        }
        for (int run = 1; run <= runs; run++) {
            for (TestSet.Entry e : set.entries().stream().limit(limit).toList()) {
                if (seconds <= maxSeconds && !done.contains(e.id() + "#" + run)) {
                    Answer answer = corrector.correct(e.id(), run, e.text());
                    ModelRun.append(file, answer);
                    seconds += answer.seconds();
                }
            }
        }
        corrector.unload();
    }
}
