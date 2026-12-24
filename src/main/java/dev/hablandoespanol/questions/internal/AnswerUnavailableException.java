package dev.hablandoespanol.questions.internal;

/** The model is not running, too slow, or gave an unusable answer. */
public class AnswerUnavailableException extends RuntimeException {
    public AnswerUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
