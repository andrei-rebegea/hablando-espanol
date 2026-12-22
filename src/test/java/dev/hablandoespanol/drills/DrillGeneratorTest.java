package dev.hablandoespanol.drills;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.GrammarTarget;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.internal.CurriculumLoader;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.dele.Skill;
import dev.hablandoespanol.drills.internal.DrillGenerator;
import dev.hablandoespanol.profile.CefrLevel;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class DrillGeneratorTest {

    private static final Curriculum CURRICULUM =
            new CurriculumLoader(new ConjugationEngine(), DeleStructure.loadDefault()).loadDefault();
    private static final DrillGenerator GENERATOR = new DrillGenerator(CURRICULUM);

    private static final List<Person> ALL = List.of(Person.values());

    private static Lesson preteriteLesson() {
        return new Lesson("t-01", 1, CefrLevel.A2, "Indefinido", 30,
                List.of(new GrammarTarget(Tense.PRETERITE, ALL)), List.of("ir", "tener", "hacer"), Skill.READING,
                List.of());
    }

    @Test
    void itemsFollowTheLesson() {
        Drill drill = GENERATOR.generate(preteriteLesson(), true, new Random(1));
        assertThat(drill.lessonId()).isEqualTo("t-01");
        assertThat(drill.items()).hasSize(15).allSatisfy(item -> {
            assertThat(item.verb()).isIn("ir", "tener", "hacer");
            assertThat(item.tense()).isEqualTo(Tense.PRETERITE);
            assertThat(item.person()).isIn(ALL);
            assertThat(item.pronoun()).isNotBlank();
            assertThat(item.tenseName()).isEqualTo("pretérito indefinido");
            assertThat(item.cue()).isIn(CURRICULUM.cues(Tense.PRETERITE));
        });
        assertThat(drill.items()).extracting(DrillItem::number)
                .containsExactlyElementsOf(java.util.stream.IntStream.rangeClosed(1, 15).boxed().toList());
    }

    @RepeatedTest(20)
    void castilianOptionOff() {
        Drill drill = GENERATOR.generate(preteriteLesson(), false, new Random());
        assertThat(drill.items()).extracting(DrillItem::person).doesNotContain(Person.VOSOTROS);
    }

    @RepeatedTest(20)
    void castilianOptionOn() {
        Drill drill = GENERATOR.generate(preteriteLesson(), true, new Random());
        assertThat(drill.items()).extracting(DrillItem::person).contains(Person.VOSOTROS);
    }

    @Test
    void castilianOptionOnEvenWhenVosotrosIsRare() {
        // One vosotros candidate among many: the guarantee must still hold.
        Lesson lesson = new Lesson("t-02", 1, CefrLevel.A2, "Mix", 30,
                List.of(new GrammarTarget(Tense.PRESENT_INDICATIVE, List.of(Person.YO, Person.TU, Person.EL)),
                        new GrammarTarget(Tense.PRETERITE, List.of(Person.VOSOTROS))),
                List.of("ser"), Skill.READING, List.of());
        for (int seed = 0; seed < 50; seed++) {
            assertThat(GENERATOR.generate(lesson, true, new Random(seed)).items())
                    .extracting(DrillItem::person).contains(Person.VOSOTROS);
        }
    }

    @Test
    void twoAttempts() {
        Drill first = GENERATOR.generate(preteriteLesson(), true, new Random(1));
        Drill second = GENERATOR.generate(preteriteLesson(), true, new Random(2));
        assertThat(second.items()).isNotEqualTo(first.items());
    }

    @Test
    void sameSeedGivesTheSameDrill() {
        assertThat(GENERATOR.generate(preteriteLesson(), true, new Random(7)))
                .isEqualTo(GENERATOR.generate(preteriteLesson(), true, new Random(7)));
    }

    @Test
    void noItemTwiceInARowAndAllCandidatesUsedBeforeRepeating() {
        Lesson small = new Lesson("t-03", 1, CefrLevel.A2, "Mini", 30,
                List.of(new GrammarTarget(Tense.PRESENT_INDICATIVE, List.of(Person.YO, Person.TU))),
                List.of("ser", "estar"), Skill.READING, List.of());
        for (int seed = 0; seed < 30; seed++) {
            List<DrillItem> items = GENERATOR.generate(small, true, new Random(seed)).items();
            for (int i = 1; i < items.size(); i++) {
                assertThat(key(items.get(i))).isNotEqualTo(key(items.get(i - 1)));
            }
            assertThat(items.subList(0, 4).stream().map(DrillGeneratorTest::key).distinct()).hasSize(4);
        }
    }

    @Test
    void everyRealLessonProducesADrillForBothOptions() {
        CURRICULUM.lessons().forEach(l -> {
            assertThat(GENERATOR.generate(l, true, new Random(3)).items()).hasSize(15);
            assertThat(GENERATOR.generate(l, false, new Random(3)).items()).hasSize(15);
        });
    }

    private static String key(DrillItem item) {
        return item.verb() + "/" + item.tense() + "/" + item.person();
    }
}
