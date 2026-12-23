package dev.hablandoespanol.writing.internal;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Compares two sentences word by word, without the model. */
public final class TextDiff {

    private static final Locale SPANISH = Locale.of("es");
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{M}\\p{N}]+|[^\\p{L}\\p{M}\\p{N}\\s]");

    /** A run of words that differ: words {@code from}..{@code fromEnd} became words {@code to}..{@code toEnd}. */
    record Hunk(int from, int fromEnd, int to, int toEnd) {
    }

    /** A piece of a sentence for display. */
    public record Segment(String text, boolean changed) {
    }

    private record Token(String text, int start, int end) {
    }

    private final String original;
    private final String corrected;
    private final List<Token> a;
    private final List<Token> b;
    private final List<Hunk> hunks = new ArrayList<>();

    public TextDiff(String original, String corrected) {
        this.original = Normalizer.normalize(original, Normalizer.Form.NFC);
        this.corrected = Normalizer.normalize(corrected, Normalizer.Form.NFC);
        this.a = tokens(this.original);
        this.b = tokens(this.corrected);
        compare();
    }

    private void compare() {
        int n = a.size();
        int m = b.size();
        int[][] common = new int[n + 1][m + 1];   // longest common subsequence of the rest
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                common[i][j] = same(i, j) ? common[i + 1][j + 1] + 1 : Math.max(common[i + 1][j], common[i][j + 1]);
            }
        }
        int i = 0;
        int j = 0;
        while (i < n || j < m) {
            int si = i;
            int sj = j;
            while (i < n || j < m) {
                if (i < n && j < m && same(i, j)) {
                    break;
                }
                if (j == m || i < n && common[i + 1][j] >= common[i][j + 1]) {
                    i++;
                } else {
                    j++;
                }
            }
            if (i > si || j > sj) {
                hunks.add(new Hunk(si, i, sj, j));
            }
            while (i < n && j < m && same(i, j)) {
                i++;
                j++;
            }
        }
    }

    /** Letter case matters only inside the sentence: "Señor" becomes "El señor" without changing "señor". */
    private boolean same(int i, int j) {
        String x = a.get(i).text();
        String y = b.get(j).text();
        return x.equals(y) || (firstWord(a, i) || firstWord(b, j)) && x.equalsIgnoreCase(y);
    }

    private static boolean firstWord(List<Token> tokens, int i) {
        return tokens.subList(0, i).stream().noneMatch(t -> isWord(t.text()));
    }

    /** The changed parts, without those that change only punctuation. */
    List<Hunk> wordHunks() {
        return hunks.stream().filter(h -> !words(a, h.from(), h.fromEnd()).isEmpty()
                || !words(b, h.to(), h.toEnd()).isEmpty()).toList();
    }

    List<String> originalWords(Hunk h) {
        return words(a, h.from(), h.fromEnd());
    }

    List<String> correctedWords(Hunk h) {
        return words(b, h.to(), h.toEnd());
    }

    /** The word before a changed part, in lower case, or an empty text. */
    String wordBefore(Hunk h, boolean inOriginal) {
        List<Token> tokens = inOriginal ? a : b;
        int i = (inOriginal ? h.from() : h.to()) - 1;
        return i >= 0 && isWord(tokens.get(i).text()) ? tokens.get(i).text().toLowerCase(SPANISH) : "";
    }

    private static List<String> words(List<Token> tokens, int from, int to) {
        return tokens.subList(from, to).stream().map(Token::text).filter(TextDiff::isWord).toList();
    }

    public List<Segment> originalSegments() {
        return segments(original, a, hunks.stream().map(h -> new int[]{h.from(), h.fromEnd()}).toList());
    }

    public List<Segment> correctedSegments() {
        return segments(corrected, b, hunks.stream().map(h -> new int[]{h.to(), h.toEnd()}).toList());
    }

    private static List<Segment> segments(String text, List<Token> tokens, List<int[]> changed) {
        List<Segment> result = new ArrayList<>();
        int at = 0;
        for (int[] c : changed) {
            if (c[0] < c[1]) {
                int start = tokens.get(c[0]).start();
                int end = tokens.get(c[1] - 1).end();
                if (start > at) {
                    result.add(new Segment(text.substring(at, start), false));
                }
                result.add(new Segment(text.substring(start, end), true));
                at = end;
            }
        }
        if (at < text.length()) {
            result.add(new Segment(text.substring(at), false));
        }
        return result;
    }

    static boolean isWord(String token) {
        return Character.isLetterOrDigit(token.charAt(0));
    }

    static List<String> wordsOf(String sentence) {
        return tokens(Normalizer.normalize(sentence, Normalizer.Form.NFC)).stream().map(Token::text)
                .filter(TextDiff::isWord).toList();
    }

    private static List<Token> tokens(String s) {
        List<Token> result = new ArrayList<>();
        Matcher m = TOKEN.matcher(s);
        while (m.find()) {
            result.add(new Token(m.group(), m.start(), m.end()));
        }
        return result;
    }

    /** Whether two sentences are equal, ignoring letter case, extra spaces and final punctuation. */
    public static boolean sameSentence(String x, String y) {
        return normalize(x).equals(normalize(y));
    }

    public static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ")
                .replaceAll("[.!?…]+$", "").strip().toLowerCase(SPANISH);
    }
}
