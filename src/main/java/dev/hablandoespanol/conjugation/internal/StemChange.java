package dev.hablandoespanol.conjugation.internal;

/**
 * Stem vowel changes of radical-changing verbs.
 * <p>
 * The strong change applies in stressed-stem forms (pienso). {@code -ir} verbs also have a weak change
 * ({@code e>i}, {@code o>u}) in the third-person preterite, the subjunctive {@code nosotros}/{@code vosotros}
 * and the gerund (sintió, durmamos, pidiendo).
 */
public enum StemChange {
    E_IE("e", "ie", "i"),
    O_UE("o", "ue", "u"),
    E_I("e", "i", "i"),
    U_UE("u", "ue", null),
    I_IE("i", "ie", null);

    private final String from;
    private final String strong;
    private final String weak;

    StemChange(String from, String strong, String weak) {
        this.from = from;
        this.strong = strong;
        this.weak = weak;
    }

    /** Parses the catalog notation, e.g. {@code "e>ie"}. */
    public static StemChange parse(String notation) {
        for (StemChange change : values()) {
            if ((change.from + ">" + change.strong).equals(notation)) {
                return change;
            }
        }
        throw new IllegalArgumentException("Unknown stem change '" + notation + "'");
    }

    /** The stem with the strong change applied to its last matching vowel. */
    String strong(String stem) {
        int i = lastVowelIndex(stem, from.charAt(0));
        // After g, ue needs a diaeresis to keep the u pronounced: agorar -> agüero.
        String replacement = this == O_UE && i > 0 && stem.charAt(i - 1) == 'g' ? "üe" : strong;
        String changed = replaceLast(stem, from, replacement);
        // A diphthong at the start of the word gets a consonant: oler -> huelo, errar -> yerro.
        if (changed.startsWith("ue")) {
            return "h" + changed;
        }
        if (changed.startsWith("ie")) {
            return "y" + changed.substring(1);
        }
        return changed;
    }

    /** The stem with the weak change of {@code -ir} verbs, or the stem unchanged if there is none. */
    String weak(String stem) {
        return weak == null ? stem : replaceLast(stem, from, weak);
    }

    private static String replaceLast(String stem, String from, String to) {
        int i = lastVowelIndex(stem, from.charAt(0));
        if (i < 0) {
            throw new IllegalStateException("Stem '" + stem + "' has no '" + from + "' to change");
        }
        return stem.substring(0, i) + to + stem.substring(i + 1);
    }

    /** Last occurrence of the vowel, skipping the silent u of gu/qu. */
    private static int lastVowelIndex(String stem, char vowel) {
        for (int i = stem.length() - 1; i >= 0; i--) {
            if (stem.charAt(i) != vowel) {
                continue;
            }
            boolean silentU = vowel == 'u' && i > 0 && (stem.charAt(i - 1) == 'q' || stem.charAt(i - 1) == 'g')
                    && i == stem.length() - 1;
            if (!silentU) {
                return i;
            }
        }
        return -1;
    }
}
