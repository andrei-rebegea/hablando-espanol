package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.dele.DeleStructure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Measures how the right lesson is found and how a local model answers from it. Only on request, because it needs
 * Ollama:
 * <pre>
 * mvn test -Dtest=LessonRagBenchmarkTest -Drag.search=true
 * mvn test -Dtest=LessonRagBenchmarkTest -Drag.answers=ALONE,FOUND,ALL,ENGINE -Drag.with="bge-m3, rules" -Drag.lessons=3
 * </pre>
 * {@code rag.with} is the name of a search in the first report. {@code -Drag.set=questions-new} chooses the second set,
 * {@code -Drag.model=} the answering model, {@code -Drag.gpu=false} keeps the search model on the processor, and
 * {@code -Drag.instructions=1} the first instructions, {@code -Drag.only=o01,n01} asks single questions without storing them. A run stops after 5 minutes of answers.
 */
class LessonRagBenchmarkTest {

    static final Path RESULTS = Path.of("src/test/resources/benchmark/lessons/results");
    private static final String INSTRUCTIONS = System.getProperty("rag.instructions", "2");
    private static final List<String> MODELS = List.of("embeddinggemma", "qwen3-embedding:0.6b", "bge-m3", "qwen3-embedding:4b");

    private final ConjugationEngine engine = new ConjugationEngine();
    private final Lessons lessons = Lessons.load(engine, DeleStructure.loadDefault());
    private final QuestionSet set = QuestionSet.load(System.getProperty("rag.set", "questions"), engine, lessons);
    private final Path results = Path.of(System.getProperty("rag.results", RESULTS.toString()))
            .resolve(System.getProperty("rag.set", "questions"));
    private final Ollama ollama = new Ollama(System.getProperty("rag.url", "http://localhost:11434"));

    @Test
    @EnabledIfSystemProperty(named = "rag.search", matches = "true")
    void search() throws IOException {
        try (var postgres = new PostgreSQLContainer(TestcontainersConfiguration.IMAGE)) {
            JdbcTemplate db = database(postgres);
            List<Reports.Found> all = new ArrayList<>();
            for (String cut : List.of("whole", "rules")) {
                var pieces = cut.equals("whole") ? lessons.whole() : lessons.rules();
                all.add(run("words (PostgreSQL), " + cut, new WordSearch(db, pieces, false)));
                Search bm25 = new WordSearch(db, pieces, true);
                all.add(run("words (BM25), " + cut, bm25));
                for (String model : MODELS) {
                    Search meaning = Search.meaning(ollama, model, pieces, true);
                    meaning.find("Hola");   // loads the model; not measured
                    all.add(run(model + ", " + cut, meaning));
                    all.add(run(model + " + BM25, " + cut, Search.combined(meaning, bm25)));
                    ollama.unload(model);
                }
            }
            Files.createDirectories(results);
            Files.writeString(results.resolve("search.json"), Ollama.JSON.writerWithDefaultPrettyPrinter().writeValueAsString(all));
            Files.writeString(results.resolve("search.md"), Reports.search(set, all));
        }
    }

    private Reports.Found run(String name, Search search) {
        Map<String, List<String>> found = new LinkedHashMap<>();
        List<Double> millis = new ArrayList<>();
        for (Question q : set.questions()) {
            long start = System.nanoTime();
            found.put(q.id(), search.find(q.text()).stream().limit(5).toList());
            millis.add((System.nanoTime() - start) / 1e6);
        }
        return new Reports.Found(name, found, Math.round(10 * Reports.median(millis)) / 10.0);
    }

    @Test
    @EnabledIfSystemProperty(named = "rag.answers", matches = ".+")
    void answers() throws IOException {
        String model = System.getProperty("rag.model", "gemma4:26b");
        String with = System.getProperty("rag.with", "");
        int n = Integer.getInteger("rag.lessons", 3);
        boolean gpu = Boolean.parseBoolean(System.getProperty("rag.gpu", "true"));
        List<String> only = Stream.of(System.getProperty("rag.only", "").split(",")).filter(s -> !s.isEmpty()).toList();
        try (var postgres = new PostgreSQLContainer(TestcontainersConfiguration.IMAGE)) {
            JdbcTemplate db = with.contains("words") || with.contains("BM25") ? database(postgres) : null;
            for (String s : System.getProperty("rag.answers").split(",")) {
                var situation = Answerer.Situation.valueOf(s.strip());
                boolean searches = situation == Answerer.Situation.FOUND || situation == Answerer.Situation.ENGINE;
                Search search = searches ? named(with, db, gpu) : null;
                var answerer = new Answerer(ollama, model, situation, INSTRUCTIONS, lessons, engine);
                ollama.unload(model);
                List<String> none = situation.all() ? List.copyOf(lessons.texts().keySet()) : List.of();
                answerer.ask(new Question("warm-up", Question.Kind.NONE, List.of(), List.of(), "Hola"), none);
                Path file = results.resolve((model + "-" + situation + "-v" + INSTRUCTIONS).replaceAll("[^A-Za-z0-9.]+", "-") + ".jsonl");
                if (only.isEmpty()) {
                    Files.createDirectories(results);
                    write(file, new Reports.Run.Setup(model, ollama.version(model), situation.name(),
                            searches ? with + ", " + n + " lessons" + (gpu ? "" : ", on the processor") : "no search",
                            INSTRUCTIONS + " " + Integer.toHexString((Answerer.instructions(situation, INSTRUCTIONS) + Ollama.JSON.writeValueAsString(Answerer.format(INSTRUCTIONS))).hashCode()),
                            LocalDate.now().toString()), StandardOpenOption.CREATE_NEW);
                }
                double seconds = 0;
                for (Question q : set.questions()) {
                    if (seconds > 300 || !only.isEmpty() && !only.contains(q.id())) {
                        continue;
                    }
                    long start = System.nanoTime();
                    List<String> given = searches ? search.find(q.text()).stream().limit(n).toList() : none;
                    GivenAnswer a = answerer.ask(q, given);
                    double took = Math.round((System.nanoTime() - start) / 1e7) / 100.0;
                    seconds += took;
                    a = new GivenAnswer(a.id(), a.coverage(), a.answer(), a.lessons(), a.given(), a.calls(), took, a.promptTokens(), a.outputTokens());
                    if (only.isEmpty()) {
                        write(file, a, StandardOpenOption.APPEND);
                    } else {
                        System.out.println("RAG " + situation + " " + Scoring.of(q, a, engine).result() + " " + a);
                    }
                }
                ollama.unload(model);
            }
        }
        if (only.isEmpty()) {
            Files.writeString(results.resolve("answers.md"), Reports.answers(set, stored(results), engine));
        }
    }

    /** Scores the stored answers again, for example after a review; needs no model. */
    @Test
    @EnabledIfSystemProperty(named = "rag.score", matches = "true")
    void scoreAgain() throws IOException {
        Files.writeString(results.resolve("answers.md"), Reports.answers(set, stored(results), engine));
    }

    private Search named(String name, JdbcTemplate db, boolean gpu) {
        var pieces = name.endsWith("rules") ? lessons.rules() : lessons.whole();
        String kind = name.substring(0, name.lastIndexOf(','));
        if (kind.startsWith("words")) {
            return new WordSearch(db, pieces, kind.contains("BM25"));
        }
        Search meaning = Search.meaning(ollama, kind.replace(" + BM25", ""), pieces, gpu);
        return kind.endsWith("+ BM25") ? Search.combined(meaning, new WordSearch(db, pieces, true)) : meaning;
    }

    private static JdbcTemplate database(PostgreSQLContainer postgres) {
        postgres.start();
        var source = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        return new JdbcTemplate(new org.springframework.jdbc.datasource.SingleConnectionDataSource(
                source.getUrl(), source.getUsername(), source.getPassword(), true));
    }

    private static void write(Path file, Object line, StandardOpenOption how) throws IOException {
        Files.writeString(file, Ollama.JSON.writeValueAsString(line) + "\n", how, StandardOpenOption.WRITE);
    }

    static List<Reports.Run> stored(Path directory) throws IOException {
        List<Reports.Run> runs = new ArrayList<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".jsonl")).sorted().toList()) {
                List<String> lines = Files.readAllLines(file);
                runs.add(new Reports.Run(Ollama.JSON.readValue(lines.getFirst(), Reports.Run.Setup.class),
                        lines.stream().skip(1).map(l -> Ollama.JSON.readValue(l, GivenAnswer.class)).toList()));
            }
        }
        return runs;
    }
}
