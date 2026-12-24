package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.llm.Ollama;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Sends one sentence at a time to a model in Ollama. The application and the correction benchmark both use it. */
public final class OllamaClient {

    /** How the model is asked. The defaults are what the application uses and what the benchmark measured. */
    public record Mode(ThinkOption think, int context, int maxTokens, boolean forcedFormat) {
        public static final Mode DEFAULT = new Mode(ThinkOption.ThinkBoolean.DISABLED, Ollama.SHARED_CONTEXT,
                3000, true);
    }

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient http;
    private final OllamaChatModel chat;
    private final String model;

    public OllamaClient(String url, String model, Duration timeout) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(timeout);
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
        // One attempt: the default would try again for minutes while the learner waits.
        this.chat = OllamaChatModel.builder().retryTemplate(new RetryTemplate(RetryPolicy.withMaxRetries(0)))
                .ollamaApi(OllamaApi.builder().baseUrl(url)
                        .restClientBuilder(RestClient.builder().requestFactory(requests)).build()).build();
        this.model = model;
    }

    /** Asks for a correction. An answer that does not follow the format has no corrected sentence. */
    public ModelAnswer correct(Instructions instructions, String sentence, Mode mode) {
        var builder = OllamaChatOptions.builder().model(model).temperature(0.0).seed(42).numCtx(mode.context())
                .numPredict(mode.maxTokens()).keepAlive(Ollama.KEEP_LOADED).thinkOption(mode.think());
        var options = (mode.forcedFormat() ? builder.format(instructions.format()) : builder).build();
        long start = System.nanoTime();
        var response = chat.call(new Prompt(List.of(new SystemMessage(instructions.text()),
                new UserMessage(sentence)), options));
        double seconds = Math.round((System.nanoTime() - start) / 1e7) / 100.0;
        var usage = response.getMetadata().getUsage();
        var result = response.getResult();
        return parse(result == null ? "" : result.getOutput().getText(), seconds,
                usage == null ? null : usage.getCompletionTokens());
    }

    /** Loads the model without asking anything, with the same context size, so that it is not loaded again. */
    public void load() {
        http.post().uri("/api/generate").body(Map.of("model", model, "keep_alive", Ollama.KEEP_LOADED,
                "options", Map.of("num_ctx", Mode.DEFAULT.context()))).retrieve().toBodilessEntity();
    }

    public static ModelAnswer parse(String answer, double seconds, Integer tokens) {
        String text = answer == null ? "" : answer;
        // Models often put JSON inside a Markdown fence when the format is not forced.
        String json = text.strip().replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
        try {
            JsonNode n = JSON.readTree(json);
            if (n.path("corrected").isString() && n.path("changes").isArray()) {
                List<ModelAnswer.Change> changes = new ArrayList<>();
                n.path("changes").forEach(c -> changes.add(new ModelAnswer.Change(c.path("from").asString(""),
                        c.path("to").asString(""), c.path("infinitive").asString(""), c.path("tense").asString(""),
                        c.path("person").asString(""), c.path("category").asString(null))));
                return new ModelAnswer(n.path("corrected").asString(), changes, n.path("explanation").asString(""),
                        text, seconds, tokens);
            }
        } catch (JacksonException e) {
            // Not the requested format; the caller decides what to do.
        }
        return new ModelAnswer(null, List.of(), null, text, seconds, tokens);
    }
}
