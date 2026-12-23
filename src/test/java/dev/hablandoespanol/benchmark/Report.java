package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.benchmark.Scorer.Score;
import dev.hablandoespanol.benchmark.TestSet.Entry;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.writing.FormCheck;
import dev.hablandoespanol.writing.MistakeCategory;
import dev.hablandoespanol.writing.WritingMistake;
import dev.hablandoespanol.writing.internal.CorrectionChecker;
import dev.hablandoespanol.writing.internal.ModelAnswer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Turns scored answers into Markdown tables. The limits were fixed before the first run. */
final class Report {

    static final int MAX_WRONGLY_CORRECTED_OF_30 = 1;
    /** The categories of the test set, in order. */
    static final List<MistakeCategory> CATEGORIES = List.of(MistakeCategory.VERB_FORM, MistakeCategory.SER_ESTAR,
            MistakeCategory.TENSE, MistakeCategory.SUBJUNCTIVE, MistakeCategory.PREPOSITION,
            MistakeCategory.PERSONAL_A, MistakeCategory.ARTICLE_GENDER, MistakeCategory.PRONOUN);
    static final double MIN_FIXED = 0.8;
    static final double MAX_MEDIAN_SECONDS = 10;

    /** The measures of one run. Counts use the first answer to each sentence. */
    record Measures(ModelRun.Setup setup, Map<Score, Integer> counts, Map<MistakeCategory, int[]> fixedByCategory,
                    Map<MistakeCategory, Integer> wrongByCategory, int mistakes, int correct, double total, double median, double slowest,
                    int engineRejected, int repeated, int unstable, Integer rightCategory) {

        int count(Score s) {
            return counts.getOrDefault(s, 0);
        }

        boolean complete() {
            return counts.values().stream().mapToInt(i -> i).sum() == mistakes + correct;
        }

        boolean fewWrongCorrections() {
            return count(Score.WRONGLY_CORRECTED) * 30 <= MAX_WRONGLY_CORRECTED_OF_30 * correct;
        }

        boolean fixesEnough() {
            return count(Score.FIXED) >= MIN_FIXED * mistakes;
        }

        boolean fastEnough() {
            return median <= MAX_MEDIAN_SECONDS;
        }

        boolean suitable() {
            return complete() && fewWrongCorrections() && fixesEnough() && fastEnough();
        }
    }

    private final TestSet set;
    private final Map<String, Entry> byId;
    private final ConjugationEngine engine = new ConjugationEngine();
    private final CorrectionChecker checker = new CorrectionChecker(engine);

    Report(TestSet set) {
        this.set = set;
        this.byId = set.entries().stream().collect(Collectors.toMap(Entry::id, Function.identity()));
    }

    Measures measure(ModelRun run) {
        Map<Score, Integer> counts = new LinkedHashMap<>();
        Map<MistakeCategory, int[]> fixed = new LinkedHashMap<>();
        Map<MistakeCategory, Integer> wrong = new LinkedHashMap<>();
        set.entries().stream().filter(Entry::hasMistake)
                .forEach(e -> fixed.computeIfAbsent(e.category(), k -> new int[2])[1]++);
        int rejected = 0;
        int rightCategory = 0;
        boolean categories = run.answers().stream().flatMap(a -> a.changes().stream()).anyMatch(c -> c.category() != null);
        for (Answer a : first(run)) {
            Entry e = byId.get(a.id());
            Score score = Scorer.score(e, a);
            counts.merge(score, 1, Integer::sum);
            if (score == Score.FIXED) {
                fixed.get(e.category())[0]++;
                rightCategory += savedCategories(e, a).contains(e.category()) ? 1 : 0;
            }
            if (score == Score.WRONGLY_CHANGED) {
                wrong.merge(e.category(), 1, Integer::sum);
            }
            if ((score == Score.WRONGLY_CHANGED || score == Score.WRONGLY_CORRECTED)
                    && Scorer.engineRejects(a, engine)) {
                rejected++;
            }
        }
        Map<String, List<Answer>> answers = run.answers().stream().collect(Collectors.groupingBy(Answer::id));
        List<List<Answer>> repeated = answers.values().stream().filter(l -> l.size() > 1).toList();
        int unstable = (int) repeated.stream().filter(l -> l.stream()
                .map(a -> Scorer.score(byId.get(a.id()), a)).distinct().count() > 1).count();
        double[] times = run.answers().stream().mapToDouble(Answer::seconds).sorted().toArray();
        int n = times.length;
        double median = n == 0 ? 0 : (times[(n - 1) / 2] + times[n / 2]) / 2;
        int mistakes = (int) set.entries().stream().filter(Entry::hasMistake).count();
        return new Measures(run.setup(), counts, fixed, wrong, mistakes, set.entries().size() - mistakes,
                first(run).stream().mapToDouble(Answer::seconds).sum(), median,
                n == 0 ? 0 : times[n - 1], rejected, repeated.size(), unstable,
                categories ? rightCategory : null);
    }

    /** The categories that the application would save for this answer. */
    List<MistakeCategory> savedCategories(Entry e, Answer a) {
        return mistakes(e, a).stream().map(WritingMistake::category).toList();
    }

    /** Whether the application would mark this correction as uncertain. */
    boolean uncertain(Entry e, Answer a) {
        return mistakes(e, a).stream().anyMatch(m -> m.formCheck() == FormCheck.UNCERTAIN);
    }

    private List<WritingMistake> mistakes(Entry e, Answer a) {
        return checker.mistakes(e.text(), new ModelAnswer(a.corrected(), a.changes(), a.explanation(), null,
                a.seconds(), a.outputTokens()));
    }

    /** All tables, the fastest runs first. */
    String markdown(Collection<ModelRun> runs) {
        List<Measures> all = runs.stream().map(this::measure)
                .sorted(Comparator.comparing((Measures m) -> !m.complete()).thenComparing(Measures::total)).toList();
        StringBuilder s = new StringBuilder();
        s.append("## Results\n\n| Model | Thinking | Instructions | Total time | Size | Fixed | Wrongly corrected "
                + "| Wrong changes | Missed | Invalid | Median | Slowest | On GPU |\n|---|---|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (Measures m : all) {
            s.append(row(m.setup().model(), m.setup().thinking(), m.setup().instructions(),
                    String.format(Locale.ROOT, "%.1f min", m.total() / 60) + (m.complete() ? "" : " (stopped)"),
                    String.format(Locale.ROOT, "%.1f GB", m.setup().sizeGb()), share(m.count(Score.FIXED), m.mistakes()),
                    share(m.count(Score.WRONGLY_CORRECTED), m.correct()), m.count(Score.WRONGLY_CHANGED),
                    m.count(Score.MISSED), m.count(Score.INVALID), seconds(m.median()), seconds(m.slowest()),
                    m.setup().gpuShare() == null ? "?"
                            : Math.round(100 * m.setup().gpuShare()) + "%, " + m.setup().gpuLayers() + " layers"));
        }
        s.append("\n## Limits\n\n| Model | Thinking | Instructions | Wrongly corrected at most 1 of 30 | Fixed at least 80% "
                + "| Median at most 10 s | Suitable |\n|---|---|---|---|---|---|---|\n");
        for (Measures m : all) {
            s.append(row(m.setup().model(), m.setup().thinking(), m.setup().instructions(), yes(m.fewWrongCorrections()), yes(m.fixesEnough()),
                    yes(m.fastEnough()), m.complete() ? yes(m.suitable()) : "incomplete"));
        }
        s.append("\n## Fixed by category (wrong changes in brackets)\n\n| Model | Thinking | Instructions |");
        for (MistakeCategory c : CATEGORIES) {
            s.append(' ').append(c.name().toLowerCase(Locale.ROOT).replace('_', ' ')).append(" |");
        }
        s.append("\n|---|---|---|").append("---|".repeat(CATEGORIES.size())).append('\n');
        for (Measures m : all) {
            List<Object> cells = new ArrayList<>(List.of(m.setup().model(), m.setup().thinking(), m.setup().instructions()));
            for (MistakeCategory c : CATEGORIES) {
                int[] f = m.fixedByCategory().getOrDefault(c, new int[2]);
                int w = m.wrongByCategory().getOrDefault(c, 0);
                cells.add(f[0] + "/" + f[1] + (w > 0 ? " (" + w + ")" : ""));
            }
            s.append(row(cells.toArray()));
        }
        s.append("\n## Checks\n\n| Model | Thinking | Instructions | Wrong answers with a verb form the engine rejects "
                + "| Repeated sentences scored differently | Right category, of the fixed |\n|---|---|---|---|---|---|\n");
        for (Measures m : all) {
            s.append(row(m.setup().model(), m.setup().thinking(), m.setup().instructions(), m.engineRejected() + " of "
                            + (m.count(Score.WRONGLY_CHANGED) + m.count(Score.WRONGLY_CORRECTED)),
                    m.repeated() == 0 ? "not repeated" : m.unstable() + " of " + m.repeated(),
                    m.rightCategory() == null ? "not asked" : m.rightCategory() + " of " + m.count(Score.FIXED)));
        }
        s.append("\n## Runs\n\n| Model | Version | Parameters | Quantization | Size | Ollama | Instructions | Date |\n"
                + "|---|---|---|---|---|---|---|---|\n");
        for (Measures m : all) {
            var u = m.setup();
            s.append(row(u.model() + " (" + u.thinking() + ")", u.digest(), u.parameters(), u.quantization(),
                    String.format(Locale.ROOT, "%.1f GB", u.sizeGb()), u.ollama(), u.instructions(), u.date()));
        }
        return s.toString();
    }

    /** The answers to look at by hand: every change that is not accepted, with the models that made it. */
    String toReview(Collection<ModelRun> runs) {
        Map<String, List<String>> models = new LinkedHashMap<>();
        for (Entry e : set.entries()) {
            for (ModelRun run : runs) {
                run.answers().stream().filter(a -> a.id().equals(e.id())).forEach(a -> {
                    Score score = Scorer.score(e, a);
                    if (score == Score.WRONGLY_CHANGED || score == Score.WRONGLY_CORRECTED) {
                        List<String> l = models.computeIfAbsent(e.id() + " | " + e.text() + " | " + a.corrected(),
                                k -> new ArrayList<>());
                        String name = run.setup().model() + "/" + run.setup().thinking() + "/v" + run.setup().instructions();
                        if (!l.contains(name)) {
                            l.add(name);
                        }
                    }
                });
            }
        }
        return models.entrySet().stream().map(x -> x.getKey() + " | " + String.join(", ", x.getValue()))
                .collect(Collectors.joining("\n"));
    }

    private static List<Answer> first(ModelRun run) {
        return run.answers().stream().filter(a -> a.run() == 1).toList();
    }

    private static String row(Object... cells) {
        return java.util.Arrays.stream(cells).map(String::valueOf).collect(Collectors.joining(" | ", "| ", " |\n"));
    }

    private static String share(int n, int of) {
        return n + "/" + of + " (" + (of == 0 ? 0 : Math.round(100.0 * n / of)) + "%)";
    }

    private static String seconds(double s) {
        return String.format(Locale.ROOT, "%.1f s", s);
    }

    private static String yes(boolean b) {
        return b ? "yes" : "no";
    }
}
