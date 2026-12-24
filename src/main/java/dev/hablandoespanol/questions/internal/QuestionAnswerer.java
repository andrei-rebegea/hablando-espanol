package dev.hablandoespanol.questions.internal;

/** Answers one question from the lessons. The only door to the language model. */
public interface QuestionAnswerer {

    /** @throws AnswerUnavailableException when there is no usable answer */
    ModelReply answer(String question);

    /** Loads the model in the background, so that the first question does not wait for it. Never fails. */
    void prepare();
}
