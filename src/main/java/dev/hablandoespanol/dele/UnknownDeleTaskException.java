package dev.hablandoespanol.dele;

/** Thrown when a DELE task identifier does not name a known task. */
public class UnknownDeleTaskException extends RuntimeException {
    public UnknownDeleTaskException(String id) {
        super("No DELE task " + id);
    }
}
