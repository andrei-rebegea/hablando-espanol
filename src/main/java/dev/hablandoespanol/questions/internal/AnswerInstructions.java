package dev.hablandoespanol.questions.internal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the model is told, and the format of its answer. A change needs a new version and new results of the lesson
 * answer benchmark; the build checks it.
 *
 * @param engine whether the model can call the conjugation engine
 */
public record AnswerInstructions(String version, String text, List<String> coverages, boolean engine) {

    private static final String TEXT = """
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
    private static final String ENGINE = """

            First decide whether the question asks for forms of a verb. If it does, call the tool conjugate_verb before \
            you answer; without a tense it gives all of them. Such a question is answered when the tool gives the forms, \
            even if no lesson does.
            """;

    /** What the application uses. */
    public static final AnswerInstructions CURRENT = version2(true);

    public static AnswerInstructions version2(boolean engine) {
        return new AnswerInstructions("2", TEXT.formatted(engine ? ENGINE : ""),
                List.of("answered", "partly", "not_in_lessons"), engine);
    }

    public Map<String, Object> format() {
        Map<String, Object> fields = new LinkedHashMap<>();   // the order matters: the model writes them in this order
        fields.put("coverage", ordered("type", "string", "enum", coverages));
        fields.put("lessons", ordered("items", Map.of("type", "string"), "type", "array"));
        fields.put("answer", Map.of("type", "string"));
        Map<String, Object> format = new LinkedHashMap<>();
        format.put("type", "object");
        format.put("properties", fields);
        format.put("required", List.copyOf(fields.keySet()));
        return format;
    }

    /** {@code Map.of} has another order in every run, which would change the fingerprint in the results. */
    private static Map<String, Object> ordered(String key1, Object value1, String key2, Object value2) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(key1, value1);
        map.put(key2, value2);
        return map;
    }
}
