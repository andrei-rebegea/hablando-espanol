package dev.hablandoespanol.writing;

/** What the conjugation engine says about a change. */
public enum FormCheck {
    /** The new verb form exists. This does not say that it is the right choice here. */
    CONFIRMED,
    /** Not a verb form, or a verb or form that the engine cannot look up. */
    NOT_CHECKED,
    /** The engine knows the verb, and the new form does not belong to it. */
    UNCERTAIN
}
