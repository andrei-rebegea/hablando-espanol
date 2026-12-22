package dev.hablandoespanol.drills;

/** How an answer compares with the expected form. */
public enum Outcome {
    /** The expected form or one of its valid variants. */
    CORRECT,
    /** Right letters, wrong or missing accent marks. */
    ACCENT_ONLY,
    /** A real form of the same verb, for another tense or person. */
    OTHER_FORM,
    /** Anything else, including a pronominal verb without its pronoun. */
    WRONG
}
