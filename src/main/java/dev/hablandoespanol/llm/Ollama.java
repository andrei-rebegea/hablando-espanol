package dev.hablandoespanol.llm;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;

/** The HTTP API of Ollama. One attempt per call: a learner is waiting. */
public final class Ollama {

    /** How long a model stays in memory after its last answer. */
    public static final String KEEP_LOADED = "10m";
    /**
     * The context size that the features share. Ollama loads the model again when the size changes, which takes about
     * 17 seconds. All lessons fit into it.
     */
    public static final int SHARED_CONTEXT = 40960;

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final RestClient http;

    public Ollama(String url, Duration timeout) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(timeout);
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }

    public JsonNode post(String path, Map<String, ?> body) {
        return JSON.readTree(http.post().uri(path).header("Content-Type", "application/json")
                .body(JSON.writeValueAsString(body)).retrieve().body(String.class));
    }

    public JsonNode get(String path) {
        return JSON.readTree(http.get().uri(path).retrieve().body(String.class));
    }
}
