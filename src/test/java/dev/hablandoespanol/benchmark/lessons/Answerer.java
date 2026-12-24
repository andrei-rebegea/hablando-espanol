package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Asks the answering model one question, in one of the four situations. */
final class Answerer {

    enum Situation {
        /** Only what the model knows. */
        ALONE,
        /** With the lessons that the search found. */
        FOUND,
        /** With all lessons. */
        ALL,
        /** With the lessons found, and the conjugation engine as a tool. */
        ENGINE,
        /** With all lessons, and the conjugation engine as a tool. */
        ALL_ENGINE;

        boolean all() {
            return this == ALL || this == ALL_ENGINE;
        }

        boolean engine() {
            return this == ENGINE || this == ALL_ENGINE;
        }
    }

    private static final String COMMON = """
            You answer grammar questions of a Romanian speaker who learns the Spanish of Spain.

            Answer with these fields:
            - "coverage": %s
            - "lessons": the ids of the lessons that you used, for example "a2-04"; empty if you used none.
            - "answer": in Romanian, one to six short sentences, with Spanish examples. Write the Spanish forms in full. \
            With coverage "no", say in one sentence that you cannot answer it%s.
            """;
    private static final String FROM_LESSONS = """

            Use only the lessons below, not your own knowledge. A lesson about a similar topic does not answer the \
            question, and neither does an example that happens to contain the word. If you would have to add a rule that \
            no lesson states, the coverage is "no", even if you know the rule.
            """;
    private static final String WITH_ENGINE = """

            For verb forms, call the tool conjugate_verb instead of relying on memory. A question about the forms of a \
            verb is covered when the tool gives them, even if no lesson does.
            """;

    /** Version 2: "no" was used to answer a question with no, and Romanian quotation marks broke the JSON. */
    private static final String VERSION_2 = """
            You answer grammar questions of a Romanian speaker who learns the Spanish of Spain. Use only the lessons \
            below, not your own knowledge.
            %s
            Answer with these fields:
            - "coverage": "answered" if the lessons answer the question; "partly" if they answer only a part of it, and \
            then say in the answer what is missing; "not_in_lessons" if they do not answer it.
            - "lessons": the ids of the lessons that you used, for example "a2-04"; empty if you used none.
            - "answer": in Romanian, one to six short sentences, with Spanish examples. Write Spanish between *asterisks* \
            and never use quotation marks. When the question asks for the forms of a verb, give all persons.

            What counts as answered:
            - A rule in a lesson also covers other verbs that the lesson names, even if their forms are not written out.
            - A lesson about a similar topic does not answer the question, and neither does an example that happens to \
            contain the word. If you notice that the lessons do not state the rule that was asked for, choose \
            "not_in_lessons" and say so in one sentence, without giving the rule yourself.
            """;
    private static final String ENGINE_2 = """

            First decide whether the question asks for forms of a verb. If it does, call the tool conjugate_verb before \
            you answer; without a tense it gives all of them. Such a question is answered when the tool gives the forms, \
            even if no lesson does.
            """;


    private final Ollama ollama;
    private final String model;
    private final Situation situation;
    private final String version;
    private final Lessons lessons;
    private final ConjugationEngine engine;

    Answerer(Ollama ollama, String model, Situation situation, String version, Lessons lessons,
             ConjugationEngine engine) {
        this.ollama = ollama;
        this.model = model;
        this.situation = situation;
        this.version = version;
        this.lessons = lessons;
        this.engine = engine;
    }

    static String instructions(Situation s, String version) {
        if (version.equals("2")) {
            if (s == Situation.ALONE) {
                throw new IllegalArgumentException("Version 2 needs lessons");
            }
            return VERSION_2.formatted(s.engine() ? ENGINE_2 : "");
        }
        if (s == Situation.ALONE) {
            return COMMON.formatted("\"yes\" if you are sure of the answer, \"partly\" if you are sure of a part, \"no\" if"
                    + " you are not sure.", "");
        }
        return COMMON.formatted("\"yes\" if the lessons below answer the question, \"partly\" if they answer only a part"
                + " of it (then say in the answer what is missing), \"no\" if they do not answer it.", " from the lessons")
                + FROM_LESSONS + (s.engine() ? WITH_ENGINE : "");
    }

    GivenAnswer ask(Question q, List<String> given) {
        StringBuilder system = new StringBuilder(instructions(situation, version));
        given.forEach(id -> system.append("\n=== Lesson ").append(id).append(" ===\n").append(lessons.texts().get(id)));
        List<Object> messages = new ArrayList<>(List.of(Map.of("role", "system", "content", system.toString()),
                Map.of("role", "user", "content", q.text())));
        List<String> calls = new ArrayList<>();
        int[] tokens = new int[2];
        if (situation.engine()) {
            // The format would keep the model from calling a tool, so it is forced only in the last request.
            for (int round = 0; round < 4; round++) {
                JsonNode message = chat(messages, true, tokens);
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
        String text = chat(messages, false, tokens).path("content").asString("");
        try {
            JsonNode n = Ollama.JSON.readTree(text);
            if (n.path("coverage").isString() && n.path("answer").isString()) {
                return new GivenAnswer(q.id(), switch (n.path("coverage").asString()) {
                    case "answered" -> "yes";
                    case "not_in_lessons" -> "no";
                    default -> n.path("coverage").asString();
                }, n.path("answer").asString(),
                        n.path("lessons").valueStream().map(JsonNode::asString).toList(), given, calls, 0, tokens[0], tokens[1]);
            }
        } catch (JacksonException e) {
            // Not the requested format; scored as invalid.
        }
        return new GivenAnswer(q.id(), null, text, List.of(), given, calls, 0, tokens[0], tokens[1]);
    }

    private JsonNode chat(List<Object> messages, boolean tool, int[] tokens) {
        Map<String, Object> body = new LinkedHashMap<>(Map.of("model", model, "messages", messages, "stream", false,
                "think", false, "keep_alive", "10m", "options", Map.of("temperature", 0, "seed", 42, "num_predict", 1200,
                        "num_ctx", situation.all() ? 40960 : 12288)));
        body.put(tool ? "tools" : "format", tool ? List.of(TOOL) : format(version));
        JsonNode answer = ollama.post("/api/chat", body);
        tokens[0] = Math.max(tokens[0], answer.path("prompt_eval_count").asInt(0));
        tokens[1] += answer.path("eval_count").asInt(0);
        return answer.path("message");
    }

    /** The same name, arguments and facts as the tool of the MCP server. */
    private String conjugate(JsonNode args) {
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

    static Map<String, Object> format(String version) {
        Map<String, Object> fields = new LinkedHashMap<>();   // the order matters: the model writes them in this order
        fields.put("coverage", Map.of("type", "string", "enum", version.equals("1") ? List.of("yes", "partly", "no")
                : List.of("answered", "partly", "not_in_lessons")));
        fields.put("lessons", Map.of("type", "array", "items", Map.of("type", "string")));
        fields.put("answer", Map.of("type", "string"));
        Map<String, Object> format = new LinkedHashMap<>();
        format.put("type", "object");
        format.put("properties", fields);
        format.put("required", List.copyOf(fields.keySet()));
        return format;
    }
}
