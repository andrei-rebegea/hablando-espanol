package dev.hablandoespanol.questions.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.llm.Ollama;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Asks a model one question about the given lessons. The application and the lesson answer benchmark both use it. */
public final class LessonModel {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int ROUNDS = 4;
    private static final int MAX_TOKENS = 1200;

    private final Ollama ollama;
    private final String model;
    private final AnswerInstructions instructions;
    private final int context;
    private final ConjugationEngine engine;

    public LessonModel(Ollama ollama, String model, AnswerInstructions instructions, int context,
                       ConjugationEngine engine) {
        this.ollama = ollama;
        this.model = model;
        this.instructions = instructions;
        this.context = context;
        this.engine = engine;
    }

    /** @param lessons the texts of the lessons by id, in order */
    public ModelReply ask(String question, Map<String, String> lessons) {
        List<Object> messages = messages(question, lessons);
        List<String> calls = new ArrayList<>();
        int[] tokens = new int[2];
        if (instructions.engine()) {
            // The format would keep the model from calling a tool, so it is forced only in the last request.
            for (int round = 0; round < ROUNDS; round++) {
                JsonNode message = chat(messages, true, MAX_TOKENS, tokens);
                if (message.path("tool_calls").isEmpty()) {
                    break;
                }
                messages.add(message);
                for (JsonNode call : message.path("tool_calls")) {
                    JsonNode args = call.path("function").path("arguments");
                    calls.add(args.path("infinitive").asString("") + " " + args.path("tense").asString("all"));
                    messages.add(Map.of("role", "tool", "tool_name", "conjugate_verb", "content", conjugate(args)));
                }
            }
        }
        return parse(chat(messages, false, MAX_TOKENS, tokens).path("content").asString(""), calls, tokens[0], tokens[1]);
    }

    /** Loads the model and lets it read the lessons, so that the first question does not wait for that. */
    public void load(Map<String, String> lessons) {
        List<Object> messages = messages("Hola", lessons);
        if (instructions.engine()) {
            chat(messages, true, 1, new int[2]);
        }
        chat(messages, false, 1, new int[2]);
    }

    private List<Object> messages(String question, Map<String, String> lessons) {
        StringBuilder system = new StringBuilder(instructions.text());
        lessons.forEach((id, text) -> system.append("\n=== Lesson ").append(id).append(" ===\n").append(text));
        return new ArrayList<>(List.of(Map.of("role", "system", "content", system.toString()),
                Map.of("role", "user", "content", question)));
    }

    static ModelReply parse(String text, List<String> calls, int promptTokens, int outputTokens) {
        try {
            JsonNode n = JSON.readTree(text);
            if (n.path("coverage").isString() && n.path("answer").isString()) {
                return new ModelReply(n.path("coverage").asString(), n.path("answer").asString(),
                        n.path("lessons").valueStream().map(l -> l.asString("")).toList(), List.copyOf(calls), text,
                        promptTokens, outputTokens);
            }
        } catch (JacksonException e) {
            // Not the requested format; the caller decides what to do.
        }
        return new ModelReply(null, text, List.of(), List.copyOf(calls), text, promptTokens, outputTokens);
    }

    private JsonNode chat(List<Object> messages, boolean tool, int maxTokens, int[] tokens) {
        Map<String, Object> body = new LinkedHashMap<>(Map.of("model", model, "messages", messages, "stream", false,
                "think", false, "keep_alive", Ollama.KEEP_LOADED, "options", Map.of("temperature", 0, "seed", 42,
                        "num_predict", maxTokens, "num_ctx", context)));
        body.put(tool ? "tools" : "format", tool ? List.of(TOOL) : instructions.format());
        JsonNode answer = ollama.post("/api/chat", body);
        tokens[0] = Math.max(tokens[0], answer.path("prompt_eval_count").asInt(0));
        tokens[1] += answer.path("eval_count").asInt(0);
        return answer.path("message");
    }

    /** The same name, arguments and facts as the tool of the MCP server. */
    String conjugate(JsonNode args) {
        try {
            var paradigm = engine.paradigm(args.path("infinitive").asString("").strip());
            String wanted = args.path("tense").asString("");
            StringBuilder text = new StringBuilder(paradigm.infinitive())
                    .append(paradigm.inCatalog() ? "\n" : " (not in the catalog; regular forms, not confirmed)\n");
            for (Tense t : wanted.isBlank() ? Tense.values() : new Tense[]{Tense.valueOf(wanted)}) {
                text.append(t).append(" (").append(t.spanishName()).append("): ");
                for (Person p : Person.values()) {
                    if (paradigm.form(t, p).exists()) {
                        text.append(p.label()).append(' ').append(String.join(" or ", paradigm.form(t, p).texts())).append("; ");
                    }
                }
                text.append('\n');
            }
            return text.toString();
        } catch (IllegalArgumentException e) {
            return "Error: " + e.getMessage() + ". Give an infinitive and one of " + Arrays.toString(Tense.values());
        }
    }

    private static final Map<String, Object> TOOL = Map.of("type", "function", "function", Map.of(
            "name", "conjugate_verb", "description", "The forms of a Spanish verb by tense and person, in Castilian Spanish"
                    + " with \"vosotros\". Use it whenever you write a verb form, also when you feel sure.",
            "parameters", Map.of("type", "object", "required", List.of("infinitive"), "properties", Map.of(
                    "infinitive", Map.of("type", "string", "description", "The infinitive, for example \"dormir\""),
                    "tense", Map.of("type", "string", "description", "One tense. Leave it out only if you need all.",
                            "enum", Arrays.stream(Tense.values()).map(Tense::name).toList())))));
}
