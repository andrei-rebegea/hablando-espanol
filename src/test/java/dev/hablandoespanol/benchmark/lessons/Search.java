package dev.hablandoespanol.benchmark.lessons;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** Finds lessons for a question. */
interface Search {

    /** Lesson ids, the best first, without repetitions. */
    List<String> find(String question);

    /** By meaning: the cosine of the angle between the vector of the question and that of every piece. */
    static Search meaning(SearchModels ollama, String model, List<Lessons.Piece> pieces, boolean gpu) {
        List<float[]> vectors = new ArrayList<>();
        List<String> texts = pieces.stream().map(p -> document(model, p)).toList();
        for (int i = 0; i < texts.size(); i += 32) {
            vectors.addAll(ollama.embed(model, texts.subList(i, Math.min(texts.size(), i + 32)), gpu));
        }
        return question -> {
            float[] q = ollama.embed(model, List.of(query(model, question)), gpu).getFirst();
            double[] scores = new double[vectors.size()];
            for (int i = 0; i < scores.length; i++) {
                for (int k = 0; k < q.length; k++) {
                    scores[i] += q[k] * vectors.get(i)[k];
                }
            }
            return ranked(pieces, scores);
        };
    }

    /** Reciprocal rank fusion: a lesson high in both lists wins; 60 is the constant of the original paper. */
    static Search combined(Search a, Search b) {
        return question -> {
            Map<String, Double> scores = new HashMap<>();
            for (List<String> list : List.of(a.find(question), b.find(question))) {
                for (int i = 0; i < list.size(); i++) {
                    scores.merge(list.get(i), 1.0 / (60 + i + 1), Double::sum);
                }
            }
            return scores.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()
                    .thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).toList();
        };
    }

    static List<String> ranked(List<Lessons.Piece> pieces, double[] scores) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) {
            if (scores[i] > 0) {
                order.add(i);
            }
        }
        order.sort(Comparator.comparingDouble((Integer i) -> -scores[i]).thenComparing(i -> i));
        return List.copyOf(new LinkedHashSet<>(order.stream().map(i -> pieces.get(i).lesson()).toList()));
    }

    /** The prefixes come from the documentation of the models. */
    private static String query(String model, String question) {
        if (model.startsWith("qwen3-embedding")) {
            return "Instruct: Given a question about Spanish grammar, retrieve the lesson that answers it\nQuery:" + question;
        }
        return model.startsWith("embeddinggemma") ? "task: search result | query: " + question : question;
    }

    private static String document(String model, Lessons.Piece p) {
        String text = p.text().startsWith("# ") ? p.text() : p.title() + "\n" + p.text();
        return model.startsWith("embeddinggemma") ? "title: " + p.title() + " | text: " + p.text() : text;
    }
}
