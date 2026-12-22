package dev.hablandoespanol.conjugation.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Spanish written-accent rules (2010 RAE orthography) for single words.
 * <p>
 * Only what conjugation needs: finding the vowel nuclei (syllables) of a word, finding the stressed vowel,
 * and writing the accent mark that the general rules require for a given stressed vowel. Consonants are not
 * distributed between syllables because the accent rules only depend on the nuclei.
 */
public final class Accentuation {

    /** Monosyllables that keep a diacritic accent. */
    private static final Set<String> DIACRITIC_MONOSYLLABLES = Set.of("dé", "sé");

    private static final String MARKED = "áéíóú";
    private static final String UNMARKED = "aeiou";

    private Accentuation() {
    }

    /** A vowel nucleus: the indices of its vowels in the word, from {@code start} to {@code end} inclusive. */
    record Nucleus(int start, int end) {
        boolean contains(int index) {
            return index >= start && index <= end;
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Public operations

    /** Number of syllables (vowel nuclei) of a word, following the orthographic rules. */
    public static int syllableCount(String word) {
        return nuclei(word, -1).size();
    }

    /**
     * Index of the stressed vowel: the vowel with a written accent, or else the one the default rules give
     * (penultimate syllable for words ending in a vowel, {@code n} or {@code s}; last syllable otherwise).
     */
    public static int stressedVowelIndex(String word) {
        for (int i = 0; i < word.length(); i++) {
            if (MARKED.indexOf(word.charAt(i)) >= 0) {
                return i;
            }
        }
        List<Nucleus> nuclei = nuclei(word, -1);
        if (nuclei.isEmpty()) {
            throw new IllegalArgumentException("No vowel in '" + word + "'");
        }
        int n = nuclei.size();
        Nucleus stressed = (n >= 2 && endsInVowelNOrS(word)) ? nuclei.get(n - 2) : nuclei.get(n - 1);
        return mainVowel(word, stressed);
    }

    /**
     * Rewrites the written accents of a word so that the vowel at {@code stressedIndex} is the stressed one.
     * Existing marks are removed first.
     */
    public static String reaccent(String word, int stressedIndex) {
        String plain = stripMarks(word);
        char stressedVowel = plain.charAt(stressedIndex);
        if (UNMARKED.indexOf(stressedVowel) < 0) {
            throw new IllegalArgumentException("No vowel at index " + stressedIndex + " in '" + word + "'");
        }
        if (needsMark(plain, stressedIndex)) {
            return plain.substring(0, stressedIndex) + mark(stressedVowel) + plain.substring(stressedIndex + 1);
        }
        return plain;
    }

    /**
     * Prepends a prefix to a word while keeping the word's stress, e.g. {@code man + ten -> mantén},
     * {@code son + rio -> sonrió}.
     */
    public static String prefix(String prefix, String word) {
        int stressed = stressedVowelIndex(word);
        return reaccent(prefix + word, prefix.length() + stressed);
    }

    /**
     * Appends unstressed material (enclitic pronouns) to a word while keeping the word's stress, e.g.
     * {@code levanta + te -> levántate}. {@code drop} characters are removed from the end of the word first
     * ({@code sentad + os} with drop 1 gives {@code sentaos}).
     */
    public static String append(String word, int drop, String suffix) {
        int stressed = stressedVowelIndex(word);
        String base = word.substring(0, word.length() - drop);
        return reaccent(base + suffix, stressed);
    }

    /**
     * Applies the 2010 rule that monosyllables carry no written accent (except diacritic ones):
     * {@code rió -> rio}, {@code fié -> fie}, {@code huís -> huis}.
     */
    public static String normalizeMonosyllable(String word) {
        if (DIACRITIC_MONOSYLLABLES.contains(word) || nuclei(word, -1).size() != 1) {
            return word;
        }
        return stripMarks(word);
    }

    public static String stripMarks(String word) {
        var sb = new StringBuilder(word.length());
        for (char c : word.toCharArray()) {
            int i = MARKED.indexOf(c);
            sb.append(i >= 0 ? UNMARKED.charAt(i) : c);
        }
        return sb.toString();
    }

    public static boolean isVowelLetter(char c) {
        return "aeiouáéíóúü".indexOf(c) >= 0;
    }

    public static char mark(char vowel) {
        int i = UNMARKED.indexOf(vowel);
        return i >= 0 ? MARKED.charAt(i) : vowel;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Rules

    private static boolean needsMark(String plain, int stressedIndex) {
        // A stressed i/u next to a strong vowel forms a hiatus and always carries a mark: envío, reúne, vestíos.
        if (isWeak(plain.charAt(stressedIndex)) && adjacentToStrong(plain, stressedIndex)) {
            return true;
        }
        List<Nucleus> nuclei = nuclei(plain, stressedIndex);
        int n = nuclei.size();
        if (n == 1) {
            return false;
        }
        int k = indexOfNucleus(nuclei, stressedIndex);
        int fromEnd = n - 1 - k;
        boolean vowelNS = endsInVowelNOrS(plain);
        return switch (fromEnd) {
            case 0 -> vowelNS;
            case 1 -> !vowelNS;
            default -> true;
        };
    }

    private static boolean adjacentToStrong(String plain, int i) {
        return (i > 0 && isStrong(plain.charAt(i - 1)) && isVowelAt(plain, i - 1))
                || (i + 1 < plain.length() && isStrong(plain.charAt(i + 1)) && isVowelAt(plain, i + 1));
    }

    private static int indexOfNucleus(List<Nucleus> nuclei, int vowelIndex) {
        for (int k = 0; k < nuclei.size(); k++) {
            if (nuclei.get(k).contains(vowelIndex)) {
                return k;
            }
        }
        throw new IllegalArgumentException("Index " + vowelIndex + " is not in a vowel nucleus");
    }

    private static boolean endsInVowelNOrS(String word) {
        char last = word.charAt(word.length() - 1);
        return "aeiouáéíóúns".indexOf(last) >= 0;
    }

    /** The vowel that carries the stress inside a nucleus: the strong one, or the second of two weak ones. */
    private static int mainVowel(String word, Nucleus nucleus) {
        for (int i = nucleus.start(); i <= nucleus.end(); i++) {
            if (isStrong(word.charAt(i))) {
                return i;
            }
        }
        return nucleus.end();
    }

    /**
     * Splits the vowels of a word into nuclei. {@code stressedWeak} is the index of a vowel to treat as if it
     * carried a written accent (so that a stressed i/u breaks a diphthong), or -1.
     */
    static List<Nucleus> nuclei(String word, int stressedWeak) {
        List<Nucleus> result = new ArrayList<>();
        int start = -1;
        int prev = -1;
        for (int i = 0; i < word.length(); i++) {
            if (!isVowelAt(word, i)) {
                if (start >= 0) {
                    result.add(new Nucleus(start, prev));
                    start = -1;
                }
                continue;
            }
            if (start < 0) {
                start = i;
            } else if (hiatus(word.charAt(prev), prev == stressedWeak, word.charAt(i), i == stressedWeak)) {
                result.add(new Nucleus(start, prev));
                start = i;
            }
            prev = i;
        }
        if (start >= 0) {
            result.add(new Nucleus(start, prev));
        }
        return result;
    }

    private static boolean hiatus(char a, boolean aStressed, char b, boolean bStressed) {
        boolean aStrong = isStrong(a);
        boolean bStrong = isStrong(b);
        boolean aAccentedWeak = isAccentedWeak(a) || (aStressed && isWeak(a));
        boolean bAccentedWeak = isAccentedWeak(b) || (bStressed && isWeak(b));
        return (aStrong && bStrong) || (aAccentedWeak && bStrong) || (aStrong && bAccentedWeak);
    }

    /**
     * Whether the letter at {@code i} is pronounced as a vowel: the {@code u} of {@code qu} and of
     * {@code gue/gui} is silent, and a final {@code y} after a vowel ({@code hoy}, {@code estoy}) is a vowel.
     */
    private static boolean isVowelAt(String word, int i) {
        char c = word.charAt(i);
        if (c == 'y') {
            return i == word.length() - 1 && i > 0 && isVowelAt(word, i - 1);
        }
        if (!isVowelLetter(c)) {
            return false;
        }
        if (c == 'u' && i > 0) {
            char before = word.charAt(i - 1);
            if (before == 'q') {
                return false;
            }
            if (before == 'g' && i + 1 < word.length() && "eiéí".indexOf(word.charAt(i + 1)) >= 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isStrong(char c) {
        return "aeoáéó".indexOf(c) >= 0;
    }

    private static boolean isWeak(char c) {
        return "iuüy".indexOf(c) >= 0;
    }

    private static boolean isAccentedWeak(char c) {
        return c == 'í' || c == 'ú';
    }
}
