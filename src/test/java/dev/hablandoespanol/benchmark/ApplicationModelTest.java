package dev.hablandoespanol.benchmark;

import dev.hablandoespanol.benchmark.TestSet.Entry;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.writing.internal.CorrectionChecker;
import dev.hablandoespanol.writing.internal.Instructions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** The application may use only what was measured. Calls no model. */
class ApplicationModelTest {

    private static final List<String> SETS = List.of("corrections", "corrections-new");

    /** @throws IllegalStateException when the results are missing or not good enough */
    private static void requireMeasured(String model, Instructions instructions) {
        for (String name : SETS) {
            Path results = CorrectionBenchmarkTest.RESULTS;
            Report report = new Report(TestSet.load(name));
            String fingerprint = OllamaCorrector.fingerprint(instructions);
            boolean measured = ModelRun.readAll(name.equals("corrections") ? results : results.resolve(name)).stream()
                    .filter(r -> r.setup().model().equals(model) && r.setup().thinking().equals("off")
                            && r.setup().instructions().equals(instructions.version())
                            && fingerprint.equals(r.setup().instructionsFingerprint()))
                    .anyMatch(r -> report.measure(r).suitable());
            if (!measured) {
                throw new IllegalStateException("No complete and suitable results of " + model + " with instructions "
                        + instructions.version() + " (" + fingerprint + ") for " + name
                        + "; run CorrectionBenchmarkTest");
            }
        }
    }

    private static String configuredModel() {
        var yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yaml"));
        return yaml.getObject().getProperty("hablando.writing.model");
    }

    @Test
    void theApplicationUsesMeasuredInstructions() {
        requireMeasured(configuredModel(), Instructions.CURRENT);
    }

    @Test
    void changesWithoutResultsAreNoticed() {
        Instructions now = Instructions.CURRENT;
        assertThatIllegalStateException().isThrownBy(() -> requireMeasured(configuredModel(),
                new Instructions(now.version(), now.text() + " ", now.format()))).withMessageContaining("corrections");
        assertThatIllegalStateException().isThrownBy(() -> requireMeasured("other:1b", now))
                .withMessageContaining("other:1b");
    }

    /** Good sentences must not get a hint about forms that do not exist. */
    @Test
    void noHintsForCorrectSentences() throws IOException {
        var checker = new CorrectionChecker(new ConjugationEngine());
        for (String set : SETS) {
            for (Entry e : TestSet.load(set).entries()) {
                for (String s : e.hasMistake() ? e.accepted() : List.of(e.text())) {
                    assertThat(checker.hint(s)).as(s).isEmpty();
                }
            }
        }
        for (String file : List.of("sentences-a2.yaml", "sentences-b1.yaml")) {
            try (Stream<String> lines = Files.lines(Path.of("src/main/resources/curriculum", file))) {
                lines.filter(l -> !l.startsWith("#") && l.chars().filter(c -> c == '|').count() == 2)
                        .map(l -> l.split("\\|")[1]).forEach(s -> assertThat(checker.hint(s)).as(s).isEmpty());
            }
        }
    }

    /** The checks must not cast doubt on good corrections. */
    @Test
    void acceptedCorrectionsAreNotUncertain() {
        for (String set : SETS) {
            TestSet sentences = TestSet.load(set);
            Report report = new Report(sentences);
            Path results = set.equals("corrections") ? CorrectionBenchmarkTest.RESULTS
                    : CorrectionBenchmarkTest.RESULTS.resolve(set);
            for (ModelRun run : ModelRun.readAll(results)) {
                for (Answer a : run.answers()) {
                    Entry e = sentences.entries().stream().filter(x -> x.id().equals(a.id())).findFirst().orElseThrow();
                    if (Scorer.score(e, a) == Scorer.Score.FIXED) {
                        assertThat(report.uncertain(e, a)).as(run.setup().model() + " " + a).isFalse();
                    }
                }
            }
        }
    }
}
