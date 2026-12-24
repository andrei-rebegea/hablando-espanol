package dev.hablandoespanol.benchmark.lessons;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * By words. PostgreSQL cuts the text into Romanian word stems, without diacritics, so that "cand" finds "când". The
 * ranking is either the one of PostgreSQL, which does not know that a rare word says more than a frequent one, or BM25,
 * which does.
 */
final class WordSearch implements Search {

    private final JdbcTemplate db;
    private final List<Lessons.Piece> pieces;
    private final boolean bm25;
    private final List<Map<String, Integer>> words = new ArrayList<>();
    private final Map<String, Integer> piecesWith = new HashMap<>();
    private final double averageLength;

    WordSearch(JdbcTemplate db, List<Lessons.Piece> pieces, boolean bm25) {
        this.db = db;
        this.pieces = pieces;
        this.bm25 = bm25;
        db.execute("CREATE EXTENSION IF NOT EXISTS unaccent");
        for (Lessons.Piece p : pieces) {
            Map<String, Integer> w = stems(p.title() + "\n" + p.text());
            words.add(w);
            w.keySet().forEach(x -> piecesWith.merge(x, 1, Integer::sum));
        }
        this.averageLength = words.stream().mapToInt(WordSearch::length).average().orElse(1);
    }

    @Override
    public List<String> find(String question) {
        double[] scores = new double[pieces.size()];
        if (!bm25) {
            String[] texts = pieces.stream().map(p -> p.title() + "\n" + p.text()).toArray(String[]::new);
            db.query("""
                    SELECT i, ts_rank(to_tsvector('romanian', unaccent(t)), q) AS score
                    FROM unnest(?::text[]) WITH ORDINALITY AS x(t, i),
                         (SELECT replace(plainto_tsquery('romanian', unaccent(?))::text, '&', '|')::tsquery AS q) y""",
                    rs -> {
                        scores[rs.getInt("i") - 1] = rs.getDouble("score");
                    }, texts, question);
            return Search.ranked(pieces, scores);
        }
        for (String word : stems(question).keySet()) {
            int with = piecesWith.getOrDefault(word, 0);
            double rarity = Math.log(1 + (pieces.size() - with + 0.5) / (with + 0.5));
            for (int i = 0; i < scores.length; i++) {
                int n = words.get(i).getOrDefault(word, 0);
                scores[i] += rarity * n * 2.2 / (n + 1.2 * (0.25 + 0.75 * length(words.get(i)) / averageLength));
            }
        }
        return Search.ranked(pieces, scores);
    }

    private Map<String, Integer> stems(String text) {
        Map<String, Integer> stems = new HashMap<>();
        db.query("SELECT lexeme, cardinality(positions) AS n FROM unnest(to_tsvector('romanian', unaccent(?)))",
                rs -> {
                    stems.put(rs.getString("lexeme"), rs.getInt("n"));
                }, text);
        return stems;
    }

    private static int length(Map<String, Integer> words) {
        return words.values().stream().mapToInt(Integer::intValue).sum();
    }
}
