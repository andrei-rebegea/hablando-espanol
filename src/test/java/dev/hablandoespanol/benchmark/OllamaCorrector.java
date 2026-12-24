package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.writing.internal.Instructions;
import dev.hablandoespanol.writing.internal.ModelAnswer;
import dev.hablandoespanol.writing.internal.OllamaClient;
import org.springframework.ai.ollama.api.ThinkOption;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Asks a local model with the client of the application, and records which model it was and how it was loaded. */
final class OllamaCorrector {

    /** Replaces the forced format for models that stop thinking when the format is forced. */
    private static final String FREE_FORMAT = """

            The JSON object has these fields, in this order: %s"corrected" (text), "changes" (list of objects with \
            "from", "to", "infinitive", "tense", "person") and "explanation" (text). Write nothing before or after it.""";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient http;
    private final OllamaClient client;
    private final OllamaClient.Mode mode;
    private final Instructions instructions;
    private final Instructions asked;
    private final String model;
    private final String thinking;
    private final boolean forcedFormat;

    /** @param level {@code off}, {@code low}, {@code high}, or {@code high-free} for high without a forced format */
    OllamaCorrector(String url, String model, String level, String version) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofMinutes(20));
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
        this.client = new OllamaClient(url, model, Duration.ofMinutes(20));
        this.instructions = TriedInstructions.version(version);
        this.model = model;
        this.forcedFormat = !level.endsWith("-free");
        this.thinking = level.replace("-free", "");
        this.asked = forcedFormat ? instructions : new Instructions(version, instructions.text()
                + FREE_FORMAT.formatted(version.equals("4") ? "\"check\" (text), " : ""), instructions.format());
        this.mode = switch (thinking) {
            case "off" -> new OllamaClient.Mode(ThinkOption.ThinkBoolean.DISABLED,
                    Integer.getInteger("benchmark.context", OllamaClient.Mode.DEFAULT.context()), 3000, forcedFormat);
            case "low" -> new OllamaClient.Mode(ThinkOption.ThinkLevel.LOW, 4096, 3000, forcedFormat);
            case "high" -> new OllamaClient.Mode(ThinkOption.ThinkLevel.HIGH, 8192, 6000, forcedFormat);
            default -> throw new IllegalArgumentException("Unknown thinking level " + thinking);
        };
    }

    Answer correct(String id, int run, String sentence) {
        ModelAnswer a = client.correct(asked, sentence, mode);
        return new Answer(id, run, a.corrected(), a.changes(), a.explanation(), a.corrected() == null ? a.raw() : null,
                a.seconds(), a.outputTokens());
    }

    /** Identifies the exact text and format, so that a change without a new version is noticed. */
    static String fingerprint(Instructions i) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest((i.text() + JSON.writeValueAsString(i.format())).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The exact version of the model and how it was loaded. Call it after the first answer. */
    ModelRun.Setup setup(String loadedSince) {
        JsonNode ollama = get("/api/version");
        String log = serviceLog(loadedSince);
        for (JsonNode m : get("/api/tags").path("models")) {
            if (m.path("name").asString("").equals(model)) {
                JsonNode d = m.path("details");
                return new ModelRun.Setup(model, forcedFormat ? thinking : thinking + ", free format", m.path("digest").asString("").substring(0, 12),
                        d.path("parameter_size").asString(""), d.path("quantization_level").asString(""),
                        Math.round(m.path("size").asLong() / 1e8) / 10.0, gpuShareFromLog(log), layersFromLog(log),
                        ollama.path("version").asString(""), instructions.version(), LocalDate.now().toString(), fingerprint(instructions));
            }
        }
        throw new IllegalStateException("Model not installed: " + model);
    }

    /** Removes the model from memory, so that the next one is loaded on an empty graphics card. */
    void unload() {
        http.post().uri("/api/generate").body(Map.of("model", model, "keep_alive", 0)).retrieve().toBodilessEntity();
    }

    private JsonNode get(String path) {
        return JSON.readTree(http.get().uri(path).retrieve().body(String.class));
    }

    private static final Pattern LAYERS = Pattern.compile("offloaded (\\d+)/(\\d+) layers to GPU");
    private static final Pattern BUFFER = Pattern.compile("load_tensors:\\s+(\\S+) model buffer size =\\s+([0-9.]+) MiB");

    /** The log of the Ollama service, or an empty text when it cannot be read. */
    private static String serviceLog(String since) {
        try {
            Process p = new ProcessBuilder("journalctl", "-u", "ollama", "--no-pager", "-o", "cat", "--since", since)
                    .redirectErrorStream(true).start();
            String log = new String(p.getInputStream().readAllBytes());
            p.waitFor();
            return log;
        } catch (IOException e) {
            return "";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "";
        }
    }

    /** Layers on the graphics card, such as "36/36"; the main model has more layers than its draft model. */
    static String layersFromLog(String log) {
        String best = null;
        int most = 0;
        Matcher m = LAYERS.matcher(log);
        while (m.find()) {
            if (Integer.parseInt(m.group(2)) > most) {
                most = Integer.parseInt(m.group(2));
                best = m.group(1) + "/" + m.group(2);
            }
        }
        return best;
    }

    /**
     * The share of the weights on the graphics card, or {@code null} if the log does not say. Ollama 0.40.25 reports
     * wrong sizes in {@code /api/ps} for models with a draft model, so the log is used instead.
     */
    static Double gpuShareFromLog(String log) {
        double gpu = 0;
        double all = 0;
        Matcher m = BUFFER.matcher(log);
        while (m.find()) {
            double size = Double.parseDouble(m.group(2));
            all += size;
            if (m.group(1).startsWith("CUDA") && !m.group(1).contains("Host")) {
                gpu += size;
            }
        }
        return all == 0 ? null : Math.round(100 * gpu / all) / 100.0;
    }
}
