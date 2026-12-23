package dev.hablandoespanol.benchmark;

import com.sun.net.httpserver.HttpServer;
import dev.hablandoespanol.benchmark.Scorer.Score;
import dev.hablandoespanol.benchmark.TestSet.Entry;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.writing.MistakeCategory;
import dev.hablandoespanol.writing.internal.Instructions;
import dev.hablandoespanol.writing.internal.ModelAnswer;
import dev.hablandoespanol.writing.internal.OllamaClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** The test set, the scoring rules, the report and the stored results. Needs neither Ollama nor a model. */
class ScoringTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();
    private static final Entry MISTAKE = new Entry("m", MistakeCategory.PREPOSITION, "Gracias para tu ayuda.",
            List.of("Gracias por tu ayuda."));
    private static final Entry CORRECT = new Entry("c", null, "Sentaos aquí, por favor.", List.of());

    private static Answer answer(String id, String corrected, ModelAnswer.Change... changes) {
        return new Answer(id, 1, corrected, List.of(changes), "", null, 2, 10);
    }

    private static Map<String, String> yaml(String mistakes, String reviewed) {
        return Map.of("mistakes", mistakes, "correct", "c | Hola.", "reviewed", reviewed);
    }

    @Test
    void theTestSetIsComplete() {
        TestSet set = TestSet.loadDefault();
        assertThat(set.entries().stream().filter(Entry::hasMistake)).hasSize(50);
        assertThat(set.entries().stream().filter(e -> !e.hasMistake())).hasSize(30);
        assertThat(set.entries().stream().map(Entry::category)).containsAll(Report.CATEGORIES);
    }

    @Test
    void theNewSentencesAreCompleteAndNotUsedForTuning() {
        TestSet set = TestSet.load("corrections-new");
        assertThat(set.entries().stream().filter(Entry::hasMistake)).hasSize(25);
        assertThat(set.entries().stream().filter(e -> !e.hasMistake())).hasSize(15);
        assertThat(set.entries().stream().map(Entry::category)).containsAll(Report.CATEGORIES);
        assertThat(set.entries().stream().map(Entry::text))
                .doesNotContainAnyElementsOf(TestSet.loadDefault().entries().stream().map(Entry::text).toList());
    }

    @Test
    void theInstructionsDoNotContainTestSentences() {
        for (Instructions i : TriedInstructions.ALL) {
            String text = i.text();
            for (String set : List.of("corrections", "corrections-new")) {
                assertThat(TestSet.load(set).entries()).noneMatch(e -> text.contains(e.text())
                        || e.accepted().stream().anyMatch(text::contains));
            }
        }
    }

    @Test
    void incompleteEntry() {
        assertThatIllegalArgumentException().isThrownBy(() -> TestSet.parse(yaml("x1 | TENSE | Hola. | ", ""), ENGINE))
                .withMessageContaining("x1").withMessageContaining("no accepted correction");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> TestSet.parse(yaml("x2 | TENSE | Hola. | hola", ""), ENGINE))
                .withMessageContaining("x2").withMessageContaining("original");
        assertThatIllegalArgumentException().isThrownBy(() -> TestSet.parse(
                yaml("x3 | VERB_FORM | Yo hazo pan. | Yo hazgo pan. | hacer presente yo", ""), ENGINE))
                .withMessageContaining("x3").withMessageContaining("hago");
    }

    @Test
    void reviewedCorrectionIsAcceptedWithAReason() {
        String mistake = "m | PREPOSITION | Gracias para tu ayuda. | Gracias por tu ayuda.";
        Answer other = answer("m", "Gracias por ayudar.");
        assertThat(Scorer.score(MISTAKE, other)).isEqualTo(Score.WRONGLY_CHANGED);
        TestSet reviewed = TestSet.parse(yaml(mistake, "m | Gracias por ayudar. | also correct"), ENGINE);
        assertThat(Scorer.score(reviewed.entries().getFirst(), other)).isEqualTo(Score.FIXED);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> TestSet.parse(yaml(mistake, "m | Gracias por ayudar. | "), ENGINE))
                .withMessageContaining("reason");
    }

    @Test
    void scores() {
        assertThat(Scorer.score(MISTAKE, answer("m", " gracias  por tu ayuda!"))).isEqualTo(Score.FIXED);
        assertThat(Scorer.score(MISTAKE, answer("m", "Gracias para tu ayuda"))).isEqualTo(Score.MISSED);
        assertThat(Scorer.score(MISTAKE, answer("m", "Gracias a tu ayuda."))).isEqualTo(Score.WRONGLY_CHANGED);
        assertThat(Scorer.score(CORRECT, answer("c", "Sentaos aquí, por favor."))).isEqualTo(Score.KEPT);
        assertThat(Scorer.score(CORRECT, answer("c", "Siéntense aquí, por favor.")))
                .isEqualTo(Score.WRONGLY_CORRECTED);
        assertThat(Scorer.score(CORRECT, answer("c", null))).isEqualTo(Score.INVALID);
    }

    @Test
    void accentsCount() {
        Entry e = new Entry("m", MistakeCategory.VERB_FORM, "Ayer el salió.", List.of("Ayer él salió."));
        assertThat(Scorer.score(e, answer("m", "Ayer el salió."))).isEqualTo(Score.MISSED);
        assertThat(Scorer.score(e, answer("m", "Ayer él salió."))).isEqualTo(Score.FIXED);
    }

    @Test
    void engineRejectsAnInventedForm() {
        var invented = new ModelAnswer.Change("hazo", "hazco", "hacer", "PRESENT_INDICATIVE", "YO", null);
        var right = new ModelAnswer.Change("hazo", "hago", "hacer", "PRESENT_INDICATIVE", "YO", null);
        var notAVerb = new ModelAnswer.Change("para", "por", "", "NONE", "NONE", null);
        assertThat(Scorer.engineRejects(answer("m", "x", invented), ENGINE)).isTrue();
        assertThat(Scorer.engineRejects(answer("m", "x", right, notAVerb), ENGINE)).isFalse();
    }

    @Test
    void answerOutsideTheFormat() {
        assertThat(OllamaClient.parse("Claro, aquí tienes", 1, 5).corrected()).isNull();
        assertThat(OllamaClient.parse("{\"corrected\": \"Ho", 1, 5).raw()).startsWith("{");
        assertThat(OllamaClient.parse("{\"corrected\":\"Hola.\",\"changes\":[]}", 1, 5).corrected())
                .isEqualTo("Hola.");
    }

    private static Report.Measures measures(int fixed, int wronglyCorrected, double seconds) {
        List<Entry> entries = new ArrayList<>();
        List<Answer> answers = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            entries.add(new Entry("m" + i, MistakeCategory.PREPOSITION, MISTAKE.text(), MISTAKE.accepted()));
            answers.add(new Answer("m" + i, 1, i < fixed ? "Gracias por tu ayuda." : MISTAKE.text(), null, "", null,
                    seconds, 1));
        }
        for (int i = 0; i < 30; i++) {
            entries.add(new Entry("c" + i, null, "Hola.", List.of()));
            answers.add(new Answer("c" + i, 1, i < wronglyCorrected ? "Buenas." : "Hola.", null, "", null, seconds, 1));
        }
        var setup = new ModelRun.Setup("m", "off", "d", "1B", "Q4", 1, 0.5, "1/2", "v", "1", "2026-12-23", null);
        return new Report(new TestSet(entries)).measure(new ModelRun(setup, answers));
    }

    @Test
    void limits() {
        assertThat(measures(40, 1, 10).suitable()).isTrue();
        assertThat(measures(39, 1, 10).suitable()).isFalse();
        assertThat(measures(40, 2, 10).suitable()).isFalse();
        assertThat(measures(40, 1, 10.1).suitable()).isFalse();
    }

    @Test
    void shareOnTheGraphicsCard() {
        assertThat(OllamaCorrector.gpuShareFromLog("""
                load_tensors:   CPU_Mapped model buffer size =  3000.00 MiB
                load_tensors:        CUDA0 model buffer size =  1000.00 MiB
                sched_reserve:      CUDA0 compute buffer size =    73.07 MiB
                """)).isEqualTo(0.25);
        assertThat(OllamaCorrector.gpuShareFromLog("nothing")).isNull();
        assertThat(OllamaCorrector.layersFromLog("""
                load_tensors: offloaded 12/36 layers to GPU
                load_tensors: offloaded 5/5 layers to GPU
                """)).isEqualTo("12/36");
    }

    /** A stand-in for Ollama: the client, the stored answers and continuing an interrupted run. */
    @Test
    void interruptedRunContinues(@TempDir Path directory) throws Exception {
        AtomicInteger chats = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        Map<String, String> replies = new HashMap<>(Map.of(
                "/api/version", "{\"version\":\"9\"}",
                "/api/generate", "{}",
                "/api/tags", "{\"models\":[{\"name\":\"fake:1\",\"digest\":\"0123456789abcdef\",\"size\":2000000000,"
                        + "\"details\":{\"parameter_size\":\"1B\",\"quantization_level\":\"Q4\"}}]}",
                "/api/chat", "{\"model\":\"fake:1\",\"created_at\":\"2026-12-23T10:00:00Z\",\"done\":true,"
                        + "\"message\":{\"role\":\"assistant\",\"content\":"
                        + "\"{\\\"corrected\\\":\\\"Hola.\\\",\\\"changes\\\":[],\\\"explanation\\\":\\\"Corect.\\\"}\"}}"));
        List<String> requests = new ArrayList<>();
        server.createContext("/", x -> {
            String path = x.getRequestURI().getPath();
            String body = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (path.equals("/api/chat")) {
                chats.incrementAndGet();
                requests.add(body);
            }
            byte[] reply = replies.get(path).getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().add("Content-Type", "application/json");
            x.sendResponseHeaders(200, reply.length);
            x.getResponseBody().write(reply);
            x.close();
        });
        server.start();
        try {
            TestSet set = new TestSet(Arrays.asList(CORRECT, MISTAKE,
                    new Entry("d", null, "Hola.", List.of())));
            var corrector = new OllamaCorrector("http://localhost:" + server.getAddress().getPort(), "fake:1", "off", "2");
            Path file = directory.resolve("fake.jsonl");
            CorrectionBenchmarkTest.run(set, corrector, file, 1, 2, 300);
            assertThat(ModelRun.read(file).answers()).extracting(Answer::id).containsExactly("c", "m");
            CorrectionBenchmarkTest.run(set, corrector, file, 1, 3, 300);
            assertThat(ModelRun.read(file).answers()).extracting(Answer::id).containsExactly("c", "m", "d");
            assertThat(chats).as("three sentences and two warm-ups").hasValue(5);
            assertThat(requests.getLast()).contains("\"think\":false").contains("\"seed\":42").contains("Hola.")
                    .doesNotContain("\"d\"");
            String format = requests.getLast().substring(requests.getLast().indexOf("\"format\""));
            assertThat(format).as("same field order in every run").containsSubsequence("\"corrected\":{",
                    "\"changes\":{", "\"from\":{", "\"to\":{", "\"infinitive\":{", "\"tense\":{",
                    "\"person\":{", "\"explanation\":{");
            assertThat(ModelRun.read(file).setup().digest()).isEqualTo("0123456789ab");
            String report = new Report(set).markdown(ModelRun.readAll(directory));
            assertThat(report).contains("| fake:1 | off | 2 | 0.0 min | 2.0 GB | 0/1 (0%) | 1/2 (50%) | 1 |");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void acceptsJsonInsideAMarkdownFence() {
        String json = "{\"corrected\": \"Hola.\", \"changes\": [], \"explanation\": \"Corect.\"}";
        for (String text : List.of(json, "```json\n" + json + "\n```", "```\n" + json + "\n```\n")) {
            assertThat(OllamaClient.parse(text, 1, 1).corrected())
                    .isEqualTo("Hola.");
        }
    }
}
