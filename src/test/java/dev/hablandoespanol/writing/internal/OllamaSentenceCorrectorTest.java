package dev.hablandoespanol.writing.internal;

import com.sun.net.httpserver.HttpServer;
import dev.hablandoespanol.llm.OllamaSettings;
import dev.hablandoespanol.writing.WritingSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** The ways in which the model can fail, with a stand-in for Ollama. */
class OllamaSentenceCorrectorTest {

    private final AtomicInteger requests = new AtomicInteger();
    private volatile String content = "";
    private volatile int status = 200;
    private volatile long delay;
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", x -> {
            requests.incrementAndGet();
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] reply = ("{\"model\":\"m\",\"created_at\":\"2026-12-23T10:00:00Z\",\"done\":true,\"message\":"
                    + "{\"role\":\"assistant\",\"content\":\"" + content.replace("\"", "\\\"") + "\"}}")
                    .getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().add("Content-Type", "application/json");
            x.sendResponseHeaders(status, reply.length);
            x.getResponseBody().write(reply);
            x.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private SentenceCorrector corrector() {
        return new OllamaSentenceCorrector(new OllamaSettings("http://localhost:" + server.getAddress().getPort(),
                Duration.ofMillis(400)), new WritingSettings("m"));
    }

    private void assertUnavailable() {
        long start = System.nanoTime();
        assertThatExceptionOfType(CorrectionUnavailableException.class)
                .isThrownBy(() -> corrector().correct("Hola."));
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(4));
    }

    @Test
    void usableAnswer() {
        content = "{\"corrected\":\"Hola.\",\"changes\":[],\"explanation\":\"Corect.\"}";
        assertThat(corrector().correct("Hola.").explanation()).isEqualTo("Corect.");
    }

    @Test
    void stoppedServer() {
        SentenceCorrector corrector = corrector();
        server.stop(0);
        assertThatExceptionOfType(CorrectionUnavailableException.class).isThrownBy(() -> corrector.correct("Hola."));
        assertThatNoException().isThrownBy(corrector::prepare);
    }

    @Test
    void slowServerIsAskedOnce() {
        delay = 1500;
        assertUnavailable();
        assertThat(requests).hasValue(1);
    }

    @Test
    void missingModel() {
        status = 404;
        assertUnavailable();
    }

    @Test
    void unusableAnswer() {
        content = "Claro, aquí tienes la frase.";
        assertUnavailable();
        content = "{\"corrected\":\"\",\"changes\":[],\"explanation\":\"\"}";
        assertUnavailable();
    }
}
