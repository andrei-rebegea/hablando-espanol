package dev.hablandoespanol.benchmark.lessons;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.llm.Ollama;
import dev.hablandoespanol.questions.internal.AnswerChecker;
import dev.hablandoespanol.questions.internal.AnswerInstructions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** The application may answer only as it was measured. Calls no model. */
class ApplicationAnswersTest {

    private static final List<String> SETS = List.of("questions", "questions-new");
    private static final ConjugationEngine ENGINE = new ConjugationEngine();
    private static final Lessons LESSONS = Lessons.load(ENGINE, DeleStructure.loadDefault());

    private static void requireMeasured(String model, AnswerInstructions instructions) throws IOException {
        for (String name : SETS) {
            QuestionSet set = QuestionSet.load(name, ENGINE, LESSONS);
            boolean measured = LessonRagBenchmarkTest.stored(LessonRagBenchmarkTest.RESULTS.resolve(name)).stream()
                    .filter(r -> r.setup().model().equals(model)
                            && r.setup().situation().equals(Answerer.Situation.ALL_ENGINE.name())
                            && r.setup().instructions().equals(Answerer.fingerprint(instructions)))
                    .anyMatch(r -> Reports.measures(set, r, ENGINE).missed(true).isEmpty());
            if (!measured) {
                throw new IllegalStateException("No complete and suitable results of " + model + " with instructions "
                        + Answerer.fingerprint(instructions) + " for " + name + "; run LessonRagBenchmarkTest");
            }
        }
    }

    private static String configuredModel() {
        var yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yaml"));
        return yaml.getObject().getProperty("hablando.questions.model");
    }

    @Test
    void theApplicationAnswersAsMeasured() throws IOException {
        requireMeasured(configuredModel(), AnswerInstructions.CURRENT);
    }

    @Test
    void changesWithoutResultsAreNoticed() {
        AnswerInstructions now = AnswerInstructions.CURRENT;
        assertThatIllegalStateException().isThrownBy(() -> requireMeasured("other:1b", now)).withMessageContaining("other:1b");
        assertThatIllegalStateException().isThrownBy(() -> requireMeasured(configuredModel(),
                new AnswerInstructions("2", now.text() + " ", now.coverages(), true)));
    }

    /** The measured lessons have 2.4 characters per token or more; the rest is for question, tables and answer. */
    @Test
    void allLessonsFitIntoTheContext() {
        int characters = LESSONS.texts().values().stream().mapToInt(String::length).sum();
        assertThat(characters / 2.4).isLessThan(32000);
        assertThat(Ollama.SHARED_CONTEXT).isGreaterThanOrEqualTo(40960);
    }

    /** No answer of the chosen approach contains an invented form, so a warning would be a false alarm. */
    @Test
    void noFalseWarnings() throws IOException {
        var checker = new AnswerChecker(ENGINE);
        for (String name : SETS) {
            for (Reports.Run run : LessonRagBenchmarkTest.stored(LessonRagBenchmarkTest.RESULTS.resolve(name))) {
                if (run.setup().situation().equals("ALL_ENGINE")) {
                    for (GivenAnswer a : run.answers()) {
                        var d = checker.details(a.answer(), a.calls(), true);
                        assertThat(d.warnings()).as(name + " " + a.id()).isEmpty();
                    }
                }
            }
        }
    }
}
