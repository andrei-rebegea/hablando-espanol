package dev.hablandoespanol.conjugation.internal;

/**
 * An infinitive split into its parts.
 *
 * @param requested  the infinitive as requested, e.g. {@code "levantarse"}
 * @param base       the infinitive without the reflexive {@code -se}, e.g. {@code "levantar"}
 * @param stem       the base without its ending, e.g. {@code "levant"}; empty for {@code ir}
 * @param group      the conjugation group
 * @param pronominal whether the verb was requested with {@code -se}
 */
public record ParsedVerb(String requested, String base, String stem, VerbGroup group, boolean pronominal) {

    /** The base infinitive without the written accent of {@code -ír} verbs: {@code reír -> reir}. */
    public String unaccentedBase() {
        return base.endsWith("ír") ? base.substring(0, base.length() - 2) + "ir" : base;
    }
}
