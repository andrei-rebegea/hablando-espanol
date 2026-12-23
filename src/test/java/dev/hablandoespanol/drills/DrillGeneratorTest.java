package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.Sentence;
import dev.hablandoespanol.curriculum.internal.CurriculumLoader;
import dev.hablandoespanol.curriculum.internal.SentenceLoader;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.drills.internal.DrillGenerator;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class DrillGeneratorTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();
    private static final Curriculum CURRICULUM =
            new CurriculumLoader(ENGINE, DeleStructure.loadDefault()).loadDefault();
    private static final DrillGenerator GENERATOR =
            new DrillGenerator(new SentenceLoader(ENGINE).loadDefault(CURRICULUM));

    @Test
    void itemsFollowTheLesson() {
        Drill drill = GENERATOR.generate("a2-15", true, new Random(1));
        assertThat(drill.lessonId()).isEqualTo("a2-15");
        assertThat(drill.items()).hasSize(15).allSatisfy(item -> {
            assertThat(item.verb()).isIn("ser", "ir", "estar", "tener");
            assertThat(item.tense()).isEqualTo(Tense.PRETERITE);
            assertThat(item.pronoun()).isNotBlank();
            assertThat(item.tenseName()).isEqualTo("pretérito indefinido");
            assertThat(item.before() + item.after()).isNotBlank();
            assertThat(item.romanian()).isNotBlank();
        });
        assertThat(drill.items()).extracting(DrillItem::number)
                .containsExactlyElementsOf(IntStream.rangeClosed(1, 15).boxed().toList());
    }

    @RepeatedTest(20)
    void castilianOptionOff() {
        assertThat(GENERATOR.generate("a2-15", false, new Random()).items())
                .extracting(DrillItem::person).doesNotContain(Person.VOSOTROS);
    }

    @Test
    void castilianOptionOnEvenWhenVosotrosIsRare() {
        List<Sentence> sentences = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            sentences.add(new Sentence("ser", Tense.PRETERITE, i == 0 ? Person.VOSOTROS : Person.YO, i + " ", ".",
                    "x", false));
        }
        var generator = new DrillGenerator(new LessonSentences(
                Map.of("t-01", new LessonSentences.Themed("Test", sentences))));
        for (int seed = 0; seed < 50; seed++) {
            assertThat(generator.generate("t-01", true, new Random(seed)).items())
                    .extracting(DrillItem::person).contains(Person.VOSOTROS);
        }
    }

    @Test
    void twoAttempts() {
        assertThat(GENERATOR.generate("a2-15", true, new Random(2)).items())
                .isNotEqualTo(GENERATOR.generate("a2-15", true, new Random(1)).items());
    }

    @Test
    void sameSeedGivesTheSameDrill() {
        assertThat(GENERATOR.generate("a2-15", true, new Random(7)))
                .isEqualTo(GENERATOR.generate("a2-15", true, new Random(7)));
    }

    @Test
    void everyLessonGivesDifferentSentencesForBothOptions() {
        CURRICULUM.lessons().forEach(l -> {
            for (boolean castilian : new boolean[]{true, false}) {
                assertThat(GENERATOR.generate(l.id(), castilian, new Random(3)).items()).as(l.id()).hasSize(15)
                        .extracting(i -> i.before() + "_" + i.after()).doesNotHaveDuplicates();
            }
        });
    }
}
