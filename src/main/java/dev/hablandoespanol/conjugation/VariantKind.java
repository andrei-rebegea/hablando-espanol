package dev.hablandoespanol.conjugation;

/**
 * Identifies one of several valid spellings of the same form.
 */
public enum VariantKind {
    /** The only (or main) form. */
    STANDARD,
    /** The {@code -ra} form of the imperfect / pluperfect subjunctive, e.g. {@code hablara}. */
    RA,
    /** The {@code -se} form of the imperfect / pluperfect subjunctive, e.g. {@code hablase}. */
    SE
}
