package dev.hablandoespanol.conjugation;

import java.util.Optional;

/**
 * The finite tenses supported by the engine: everything needed up to DELE B2.
 * <p>
 * The pretérito anterior and the future subjunctive are intentionally not supported.
 * The imperative is modelled as two tenses, one per {@link Polarity}.
 */
public enum Tense {
    PRESENT_INDICATIVE(Mood.INDICATIVE, "presente", false),
    PRESENT_PERFECT(Mood.INDICATIVE, "pretérito perfecto compuesto", true),
    PRETERITE(Mood.INDICATIVE, "pretérito indefinido", false),
    IMPERFECT(Mood.INDICATIVE, "pretérito imperfecto", false),
    PLUPERFECT(Mood.INDICATIVE, "pretérito pluscuamperfecto", true),
    FUTURE(Mood.INDICATIVE, "futuro simple", false),
    FUTURE_PERFECT(Mood.INDICATIVE, "futuro compuesto", true),
    CONDITIONAL(Mood.INDICATIVE, "condicional simple", false),
    CONDITIONAL_PERFECT(Mood.INDICATIVE, "condicional compuesto", true),

    PRESENT_SUBJUNCTIVE(Mood.SUBJUNCTIVE, "presente de subjuntivo", false),
    IMPERFECT_SUBJUNCTIVE(Mood.SUBJUNCTIVE, "pretérito imperfecto de subjuntivo", false),
    PRESENT_PERFECT_SUBJUNCTIVE(Mood.SUBJUNCTIVE, "pretérito perfecto de subjuntivo", true),
    PLUPERFECT_SUBJUNCTIVE(Mood.SUBJUNCTIVE, "pretérito pluscuamperfecto de subjuntivo", true),

    IMPERATIVE_AFFIRMATIVE(Mood.IMPERATIVE, "imperativo afirmativo", false),
    IMPERATIVE_NEGATIVE(Mood.IMPERATIVE, "imperativo negativo", false);

    private final Mood mood;
    private final String spanishName;
    private final boolean compound;

    Tense(Mood mood, String spanishName, boolean compound) {
        this.mood = mood;
        this.spanishName = spanishName;
        this.compound = compound;
    }

    public Mood mood() {
        return mood;
    }

    /** Traditional Spanish name of the tense, e.g. {@code "pretérito indefinido"}. */
    public String spanishName() {
        return spanishName;
    }

    /** Whether the tense is built with {@code haber} + past participle. */
    public boolean isCompound() {
        return compound;
    }

    /** The polarity, present only for the two imperative tenses. */
    public Optional<Polarity> polarity() {
        return switch (this) {
            case IMPERATIVE_AFFIRMATIVE -> Optional.of(Polarity.AFFIRMATIVE);
            case IMPERATIVE_NEGATIVE -> Optional.of(Polarity.NEGATIVE);
            default -> Optional.empty();
        };
    }
}
