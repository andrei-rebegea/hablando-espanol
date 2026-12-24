package dev.hablandoespanol.benchmark.lessons;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The few calls of the Ollama API that this benchmark needs. */
final class Ollama {

    static final JsonMapper JSON = JsonMapper.builder().build();
    private final RestClient http;

    Ollama(String url) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofMinutes(3));
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }

    JsonNode post(String path, Map<String, ?> body) {
        return JSON.readTree(http.post().uri(path).header("Content-Type", "application/json")
                .body(JSON.writeValueAsString(body)).retrieve().body(String.class));
    }

    /** One vector per text. {@code gpu} false keeps the model on the processor, away from the answering model. */
    List<float[]> embed(String model, List<String> texts, boolean gpu) {
        JsonNode answer = post("/api/embed", Map.of("model", model, "input", texts, "truncate", false, "keep_alive", "10m",
                "options", gpu ? Map.of() : Map.of("num_gpu", 0)));
        List<float[]> vectors = new ArrayList<>();
        for (JsonNode v : answer.path("embeddings")) {
            float[] vector = new float[v.size()];
            double length = 0;
            for (int i = 0; i < vector.length; i++) {
                vector[i] = (float) v.get(i).asDouble();
                length += vector[i] * vector[i];
            }
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= (float) Math.sqrt(length);
            }
            vectors.add(vector);
        }
        if (vectors.size() != texts.size()) {
            throw new IllegalStateException("Expected " + texts.size() + " vectors from " + model + ", got " + vectors.size());
        }
        return vectors;
    }

    void unload(String model) {
        post("/api/generate", Map.of("model", model, "keep_alive", 0));
    }

    /** Version of the model and of Ollama, for the results. */
    String version(String model) {
        for (JsonNode m : JSON.readTree(http.get().uri("/api/tags").retrieve().body(String.class)).path("models")) {
            if (m.path("name").asString("").equals(model) || m.path("name").asString("").equals(model + ":latest")) {
                return m.path("digest").asString("").substring(0, 12) + ", Ollama "
                        + JSON.readTree(http.get().uri("/api/version").retrieve().body(String.class)).path("version").asString("");
            }
        }
        throw new IllegalStateException("Model not installed: " + model);
    }
}
