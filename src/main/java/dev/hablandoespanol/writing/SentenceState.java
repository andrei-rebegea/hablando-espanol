package dev.hablandoespanol.writing;

public enum SentenceState {
    /** Saved, not corrected yet: the model did not answer. */
    WAITING,
    CORRECTED,
    NO_MISTAKE_FOUND
}
