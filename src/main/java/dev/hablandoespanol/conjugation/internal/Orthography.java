package dev.hablandoespanol.conjugation.internal;

/**
 * Joins a stem and an ending, applying the spelling rules that keep the pronunciation of the stem and the
 * rules for vowel-final stems.
 */
final class Orthography {

    private Orthography() {
    }

    /**
     * @param stem      the stem, possibly already changed (pienso) or irregular (tuv, teng)
     * @param ending    the ending
     * @param group     the conjugation group of the verb
     * @param spelling  whether to apply the consonant spelling changes (c>qu, g>j, ...). Off for stems that
     *                  are already written in their final form, such as subjunctive stems taken from an
     *                  irregular {@code yo} form (teng-a, conozc-a)
     * @param uirClass  whether the verb is a {@code -uir} verb that inserts {@code y} (construyo)
     */
    static String join(String stem, String ending, VerbGroup group, boolean spelling, boolean uirClass) {
        if (ending.isEmpty()) {
            return stem;
        }
        char first = ending.charAt(0);

        // -uir verbs: y between the stem and an ending that starts with a, e or o (construyo, construya).
        if (uirClass && "aeoáéó".indexOf(first) >= 0) {
            return unDiaeresis(stem) + "y" + ending;
        }

        if (endsInVowelSound(stem)) {
            char last = stem.charAt(stem.length() - 1);
            if (first == 'i' && ending.length() > 1 && isVowel(ending.charAt(1))) {
                // ri + ió -> rió, ri + iendo -> riendo
                if (last == 'i' || last == 'í') {
                    return stem + ending.substring(1);
                }
                // le + ió -> leyó, constru + iendo -> construyendo
                return unDiaeresis(stem) + "y" + ending.substring(1);
            }
            if (first == 'i' && "aeo".indexOf(last) >= 0) {
                // le + iste -> leíste, ca + ido -> caído (but constru + iste stays construiste)
                return stem + "í" + ending.substring(1);
            }
            return stem + ending;
        }

        // ñ and ll absorb the i of a diphthong: tiñ + ió -> tiñó, zambull + iendo -> zambullendo.
        if ((stem.endsWith("ñ") || stem.endsWith("ll")) && first == 'i' && ending.length() > 1
                && isVowel(ending.charAt(1))) {
            return stem + ending.substring(1);
        }

        if (!spelling) {
            return stem + ending;
        }
        boolean front = "eéií".indexOf(first) >= 0;
        boolean back = "aoáóuú".indexOf(first) >= 0;
        if (group == VerbGroup.AR && front) {
            if (stem.endsWith("gu")) {
                return cut(stem, 2) + "gü" + ending;      // averigu + é -> averigüé
            }
            if (stem.endsWith("c")) {
                return cut(stem, 1) + "qu" + ending;      // busc + é -> busqué
            }
            if (stem.endsWith("g")) {
                return cut(stem, 1) + "gu" + ending;      // lleg + é -> llegué
            }
            if (stem.endsWith("z")) {
                return cut(stem, 1) + "c" + ending;       // empez + é -> empecé
            }
        }
        if (group != VerbGroup.AR && back) {
            if (stem.endsWith("gu")) {
                return cut(stem, 2) + "g" + ending;       // sigu + o -> sigo
            }
            if (stem.endsWith("qu")) {
                return cut(stem, 2) + "c" + ending;       // delinqu + o -> delinco
            }
            if (stem.endsWith("c")) {
                return cut(stem, 1) + "z" + ending;       // venc + o -> venzo, hic + o -> hizo
            }
            if (stem.endsWith("g")) {
                return cut(stem, 1) + "j" + ending;       // cog + o -> cojo
            }
        }
        return stem + ending;
    }

    /** Whether the stem ends in a pronounced vowel (the u of gu/qu is silent). */
    static boolean endsInVowelSound(String stem) {
        if (stem.isEmpty()) {
            return false;
        }
        char last = stem.charAt(stem.length() - 1);
        if (!isVowel(last)) {
            return false;
        }
        if (last == 'u' && stem.length() > 1) {
            char before = stem.charAt(stem.length() - 2);
            return before != 'q' && before != 'g';
        }
        return true;
    }

    private static boolean isVowel(char c) {
        return Accentuation.isVowelLetter(c);
    }

    private static String unDiaeresis(String stem) {
        return stem.endsWith("ü") ? cut(stem, 1) + "u" : stem;
    }

    private static String cut(String s, int n) {
        return s.substring(0, s.length() - n);
    }
}
