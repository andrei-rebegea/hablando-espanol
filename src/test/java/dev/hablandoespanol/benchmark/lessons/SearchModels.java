package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.llm.Ollama;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The calls of the Ollama API that only this benchmark needs. */
final class SearchModels {

    static final JsonMapper JSON = JsonMapper.builder().build();
    private final Ollama ollama;

    SearchModels(String url) {
        this.ollama = new Ollama(url, Duration.ofMinutes(3));
    }

    Ollama ollama() {
        return ollama;
    }

    /** One vector per text. {@code gpu} false keeps the model on the processor, away from the answering model. */
    List<float[]> embed(String model, List<String> texts, boolean gpu) {
        JsonNode answer = ollama.post("/api/embed", Map.of("model", model, "input", texts, "truncate", false, "keep_alive", "10m",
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
        ollama.post("/api/generate", Map.of("model", model, "keep_alive", 0));
    }

    /** Version of the model and of Ollama, for the results. */
    String version(String model) {
        for (JsonNode m : ollama.get("/api/tags").path("models")) {
            if (m.path("name").asString("").equals(model) || m.path("name").asString("").equals(model + ":latest")) {
                return m.path("digest").asString("").substring(0, 12) + ", Ollama "
                        + ollama.get("/api/version").path("version").asString("");
            }
        }
        throw new IllegalStateException("Model not installed: " + model);
    }
}
