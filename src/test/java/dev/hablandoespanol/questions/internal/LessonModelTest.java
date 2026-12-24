package dev.hablandoespanol.questions.internal;

import com.sun.net.httpserver.HttpServer;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.llm.Ollama;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The rounds with the conjugation engine and unusual answers, with a stand-in for Ollama. */
class LessonModelTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String NO_CALL = "{\"role\":\"assistant\",\"content\":\"\"}";
    private static final String ANSWER = "{\"coverage\":\"answered\",\"lessons\":[\"a2-15\"],\"answer\":\"*tuve*\"}";

    private final List<JsonNode> requests = new CopyOnWriteArrayList<>();
    private final Queue<String> replies = new ArrayDeque<>();
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/chat", x -> {
            requests.add(JSON.readTree(x.getRequestBody().readAllBytes()));
            byte[] reply = ("{\"message\":" + replies.remove() + ",\"prompt_eval_count\":9,\"eval_count\":2}")
                    .getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().add("Content-Type", "application/json");
            x.sendResponseHeaders(200, reply.length);
            x.getResponseBody().write(reply);
            x.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private LessonModel model() {
        return new LessonModel(new Ollama("http://localhost:" + server.getAddress().getPort(), Duration.ofSeconds(2)),
                "m", AnswerInstructions.CURRENT, Ollama.SHARED_CONTEXT, new ConjugationEngine());
    }

    private static String call(String infinitive, String tense) {
        return "{\"role\":\"assistant\",\"content\":\"\",\"tool_calls\":[{\"function\":{\"name\":\"conjugate_verb\","
                + "\"arguments\":{\"infinitive\":\"" + infinitive + "\",\"tense\":\"" + tense + "\"}}}]}";
    }

    private static String content(String text) {
        return "{\"role\":\"assistant\",\"content\":" + JSON.writeValueAsString(text) + "}";
    }

    @Test
    void theEngineAnswersTheModel() {
        replies.addAll(List.of(call("tener", "PRETERITE"), call("tener", "PAST"), NO_CALL, content(ANSWER)));
        ModelReply reply = model().ask("Cum e tener?", Map.of("a2-15", "Lecția"));

        assertThat(reply.calls()).containsExactly("tener PRETERITE", "tener PAST");
        assertThat(reply.answer()).isEqualTo("*tuve*");
        assertThat(reply.lessons()).containsExactly("a2-15");
        assertThat(requests).hasSize(4);
        assertThat(requests.getFirst().at("/messages/0/content").asString()).contains("=== Lesson a2-15 ===\nLecția");
        assertThat(requests.getFirst().at("/options/num_ctx").asInt()).isEqualTo(Ollama.SHARED_CONTEXT);
        assertThat(requests.getLast().at("/messages/3/content").asString()).contains("vosotros tuvisteis");
        assertThat(requests.getLast().at("/messages/5/content").asString()).startsWith("Error").contains("PRETERITE");
        assertThat(requests.getLast().has("format")).isTrue();
        assertThat(requests.getLast().has("tools")).as("the format is forced only in the last request").isFalse();
    }

    @Test
    void otherAnswers() {
        replies.addAll(List.of(NO_CALL, content("Nu știu.")));
        ModelReply reply = model().ask("?", Map.of());
        assertThat(reply.coverage()).isNull();
        assertThat(reply.raw()).isEqualTo("Nu știu.");
        assertThat(LessonModel.parse("{\"coverage\":\"answered\"}", List.of(), 1, 1).coverage()).isNull();
        assertThat(LessonModel.parse("", List.of(), 1, 1).coverage()).isNull();
    }

    @Test
    void stoppedServer() {
        LessonModel model = model();
        server.stop(0);
        assertThatThrownBy(() -> model.ask("?", Map.of())).isInstanceOf(RuntimeException.class);
    }
}
