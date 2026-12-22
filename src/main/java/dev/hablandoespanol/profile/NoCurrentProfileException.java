package dev.hablandoespanol.profile;

/** Thrown when learner data is requested but no profile was chosen. */
public class NoCurrentProfileException extends RuntimeException {
    public NoCurrentProfileException() {
        super("No current profile");
    }
}
