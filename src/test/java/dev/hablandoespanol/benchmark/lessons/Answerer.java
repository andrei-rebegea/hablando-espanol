package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.llm.Ollama;
import dev.hablandoespanol.questions.internal.AnswerInstructions;
import dev.hablandoespanol.questions.internal.LessonModel;
import dev.hablandoespanol.questions.internal.ModelReply;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Asks the answering model one question, with the code of the application, in one of the situations. */
final class Answerer {

    private static final JsonMapper JSON = JsonMapper.builder().build();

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

    private final LessonModel model;
    private final Lessons lessons;

    Answerer(Ollama ollama, String model, Situation situation, String version, Lessons lessons,
             ConjugationEngine engine) {
        this.model = new LessonModel(ollama, model, instructions(situation, version),
                situation.all() ? Ollama.SHARED_CONTEXT : 12288, engine);
        this.lessons = lessons;
    }

    static AnswerInstructions instructions(Situation s, String version) {
        if (version.equals("2")) {
            if (s == Situation.ALONE) {
                throw new IllegalArgumentException("Version 2 needs lessons");
            }
            return AnswerInstructions.version2(s.engine());
        }
        String text = s == Situation.ALONE
                ? COMMON.formatted("\"yes\" if you are sure of the answer, \"partly\" if you are sure of a part, \"no\" if"
                + " you are not sure.", "")
                : COMMON.formatted("\"yes\" if the lessons below answer the question, \"partly\" if they answer only a part"
                + " of it (then say in the answer what is missing), \"no\" if they do not answer it.", " from the lessons")
                + FROM_LESSONS + (s.engine() ? WITH_ENGINE : "");
        return new AnswerInstructions("1", text, List.of("yes", "partly", "no"), s.engine());
    }

    /** Identifies the exact text and format in the results. */
    static String fingerprint(AnswerInstructions i) {
        return i.version() + " " + Integer.toHexString((i.text() + JSON.writeValueAsString(i.format())).hashCode());
    }

    GivenAnswer ask(Question q, List<String> given) {
        Map<String, String> texts = new LinkedHashMap<>();
        given.forEach(id -> texts.put(id, lessons.texts().get(id)));
        ModelReply a = model.ask(q.text(), texts);
        String coverage = switch (a.coverage()) {
            case "answered" -> "yes";
            case "not_in_lessons" -> "no";
            case null -> null;
            default -> a.coverage();
        };
        return new GivenAnswer(q.id(), coverage, a.answer(), a.lessons(), given, a.calls(), 0, a.promptTokens(),
                a.outputTokens());
    }
}
