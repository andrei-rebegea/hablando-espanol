package dev.hablandoespanol.questions;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.List;

/**
 * A learner's question and its answer.
 *
 * @param answer       the answer in Romanian, with Spanish between asterisks; {@code null} while waiting
 * @param lessons      ids of existing lessons that the answer names, separated by commas
 * @param engineCalls  what the model asked the conjugation engine, separated by commas: "tener all"
 * @param reported     whether the learner thinks that the answer is wrong
 * @param instructions the version of the instructions given to the model
 * @param rawAnswer    the answer of the model as it came, so that old answers can be checked again
 */
@Table("grammar_question")
public record GrammarQuestion(@Id Long id, long profileId, String question, QuestionState state, String answer,
                              String lessons, String engineCalls, boolean reported, String model, String instructions,
                              String rawAnswer, Double seconds, Instant askedAt) {

    static GrammarQuestion waiting(long profileId, String question, Instant askedAt) {
        return new GrammarQuestion(null, profileId, question, QuestionState.WAITING, null, null, null, false, null,
                null, null, null, askedAt);
    }

    public GrammarQuestion withId(Long id) {
        return new GrammarQuestion(id, profileId, question, state, answer, lessons, engineCalls, reported, model,
                instructions, rawAnswer, seconds, askedAt);
    }

    GrammarQuestion withReported(boolean reported) {
        return new GrammarQuestion(id, profileId, question, state, answer, lessons, engineCalls, reported, model,
                instructions, rawAnswer, seconds, askedAt);
    }

    public boolean isWaiting() {
        return state == QuestionState.WAITING;
    }

    public List<String> lessonIds() {
        return split(lessons);
    }

    public List<String> calls() {
        return split(engineCalls);
    }

    private static List<String> split(String text) {
        return text == null || text.isEmpty() ? List.of() : List.of(text.split(","));
    }
}
