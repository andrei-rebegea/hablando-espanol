package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Asks a local Ollama model to correct one sentence at a time, with the same instructions for every model. */
final class OllamaCorrector {

    static final String INSTRUCTIONS_VERSION = "2";
    static final String INSTRUCTIONS = """
            You correct Spanish sentences written by adult Romanian speakers who are learning Spanish as spoken in Spain.

            Rules:
            - The sentence may be correct or may contain a mistake. If it is correct, return it exactly as it is, \
            with an empty list of changes.
            - Correct only real mistakes of grammar, spelling or word choice, with the smallest possible change. \
            Do not improve the style and do not replace words that are already correct.
            - Forms with "vosotros" are correct, as is the present perfect for things that happened today.
            - "changes" lists each part you changed. When you changed a verb form, also give the infinitive, the tense \
            and the person of the new form; otherwise use an empty infinitive and NONE.
            - "explanation" explains the rule to the learner in Romanian, in one or two short sentences. If the \
            sentence is correct, say so in Romanian.

            Answer only with JSON.""";

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Map<String, Object> FORMAT = format();

    private final RestClient http;
    private final OllamaChatModel chat;
    private final String model;
    private final String thinking;

    /** @param thinking {@code off}, {@code low} or {@code high} */
    OllamaCorrector(String url, String model, String thinking) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofMinutes(20));
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
        this.chat = OllamaChatModel.builder().ollamaApi(OllamaApi.builder().baseUrl(url)
                .restClientBuilder(RestClient.builder().requestFactory(requests)).build()).build();
        this.model = model;
        this.thinking = thinking;
    }

    Answer correct(String id, int run, String sentence) {
        ThinkOption think = switch (thinking) {
            case "off" -> ThinkOption.ThinkBoolean.DISABLED;
            case "low" -> ThinkOption.ThinkLevel.LOW;
            case "high" -> ThinkOption.ThinkLevel.HIGH;
            default -> throw new IllegalArgumentException("Unknown thinking level " + thinking);
        };
        boolean high = thinking.equals("high");   // long thoughts need more room
        var options = OllamaChatOptions.builder().model(model).temperature(0.0).seed(42)
                .numCtx(high ? 8192 : 4096).numPredict(high ? 6000 : 3000).keepAlive("10m").format(FORMAT).thinkOption(think).build();
        long start = System.nanoTime();
        ChatResponse response = chat.call(new Prompt(List.of(new SystemMessage(INSTRUCTIONS),
                new UserMessage(sentence)), options));
        double seconds = Math.round((System.nanoTime() - start) / 1e7) / 100.0;
        var usage = response.getMetadata().getUsage();
        Integer tokens = usage == null ? null : usage.getCompletionTokens();
        var result = response.getResult();
        return parse(id, run, result == null ? "" : result.getOutput().getText(), seconds, tokens);
    }

    static Answer parse(String id, int run, String text, double seconds, Integer tokens) {
        try {
            JsonNode n = JSON.readTree(text == null ? "" : text);
            if (n.path("corrected").isString() && n.path("changes").isArray()) {
                List<Answer.Change> changes = new ArrayList<>();
                n.path("changes").forEach(c -> changes.add(new Answer.Change(c.path("from").asString(""),
                        c.path("to").asString(""), c.path("infinitive").asString(""), c.path("tense").asString(""),
                        c.path("person").asString(""))));
                return new Answer(id, run, n.path("corrected").asString(), changes, n.path("explanation").asString(""),
                        null, seconds, tokens);
            }
        } catch (JacksonException e) {
            // Scored as invalid below.
        }
        return new Answer(id, run, null, List.of(), null, text == null ? "" : text, seconds, tokens);
    }

    /** The exact version of the model and how it was loaded. Call it after the first answer. */
    ModelRun.Setup setup(String loadedSince) {
        JsonNode version = get("/api/version");
        String log = serviceLog(loadedSince);
        for (JsonNode m : get("/api/tags").path("models")) {
            if (m.path("name").asString("").equals(model)) {
                JsonNode d = m.path("details");
                return new ModelRun.Setup(model, thinking, m.path("digest").asString("").substring(0, 12),
                        d.path("parameter_size").asString(""), d.path("quantization_level").asString(""),
                        Math.round(m.path("size").asLong() / 1e8) / 10.0, gpuShareFromLog(log), layersFromLog(log),
                        version.path("version").asString(""), INSTRUCTIONS_VERSION, LocalDate.now().toString());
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

    /**
     * The JSON schema of an answer. Models write the fields in the order of the schema, so the order is fixed:
     * {@code Map.of} would change it from one run to the next, and models would not be compared fairly.
     */
    static Map<String, Object> format() {
        Map<String, Object> text = Map.of("type", "string");
        List<String> tenses = Stream.concat(Stream.of("NONE"), Arrays.stream(Tense.values()).map(Enum::name)).toList();
        List<String> persons = Stream.concat(Stream.of("NONE"), Arrays.stream(Person.values()).map(Enum::name)).toList();
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("from", text);
        change.put("to", text);
        change.put("infinitive", text);
        change.put("tense", options(tenses));
        change.put("person", options(persons));
        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("type", "array");
        changes.put("items", object(change));
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("corrected", text);
        answer.put("changes", changes);
        answer.put("explanation", text);
        return object(answer);
    }

    private static Map<String, Object> options(List<String> values) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "string");
        m.put("enum", values);
        return m;
    }

    private static Map<String, Object> object(Map<String, Object> properties) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "object");
        m.put("properties", properties);
        m.put("required", List.copyOf(properties.keySet()));
        return m;
    }
}
