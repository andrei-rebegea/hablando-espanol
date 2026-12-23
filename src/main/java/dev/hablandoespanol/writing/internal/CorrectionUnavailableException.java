package dev.hablandoespanol.writing.internal;

/** The model is not running, too slow, or gave an unusable answer. */
public class CorrectionUnavailableException extends RuntimeException {
    public CorrectionUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
