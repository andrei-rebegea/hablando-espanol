package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.internal.CurriculumLoader;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.dele.Skill;
import dev.hablandoespanol.profile.CefrLevel;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Scenarios of the curriculum spec against the real lesson file. */
class CurriculumFileTest {

    static final Curriculum CURRICULUM =
            new CurriculumLoader(new ConjugationEngine(), DeleStructure.loadDefault()).loadDefault();

    @Test
    void lessonSequence() {
        List<Lesson> lessons = CURRICULUM.lessons();
        assertThat(lessons).extracting(Lesson::position)
                .containsExactlyElementsOf(java.util.stream.IntStream.rangeClosed(1, lessons.size()).boxed().toList());
        int lastA2 = lessons.stream().filter(l -> l.level() == CefrLevel.A2).mapToInt(Lesson::position).max().orElseThrow();
        int firstB1 = lessons.stream().filter(l -> l.level() == CefrLevel.B1).mapToInt(Lesson::position).min().orElseThrow();
        assertThat(lastA2).isLessThan(firstB1);
        assertThat(lessons).extracting(Lesson::level).containsOnly(CefrLevel.A2, CefrLevel.B1);
        assertThat(lessons).extracting(Lesson::minutes).containsOnly(30);
        assertThat(lessons).extracting(Lesson::id).doesNotHaveDuplicates();
        assertThat(lessons).allSatisfy(l -> assertThat(l.title()).isNotBlank());
    }

    @Test
    void aLessonsTags() {
        Lesson irregularPreterite = CURRICULUM.lesson("a2-16").orElseThrow();
        assertThat(irregularPreterite.tenses()).contains(Tense.PRETERITE);
        assertThat(irregularPreterite.verbs()).contains("hacer", "poder", "venir");
        assertThat(irregularPreterite.skill()).isEqualTo(Skill.READING);
        assertThat(irregularPreterite.deleTasks()).contains("B2.P1.T4");
    }

    @Test
    void coverageCheck() {
        Set<Tense> covered = CURRICULUM.lessons().stream().flatMap(l -> l.tenses().stream())
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Tense.class)));
        assertThat(covered).contains(Tense.PRESENT_INDICATIVE, Tense.PRESENT_PERFECT, Tense.PRETERITE,
                Tense.IMPERFECT, Tense.FUTURE, Tense.CONDITIONAL, Tense.PLUPERFECT, Tense.IMPERATIVE_AFFIRMATIVE,
                Tense.IMPERATIVE_NEGATIVE, Tense.PRESENT_SUBJUNCTIVE);
    }

    @Test
    void presentTenseCoversRegularStemChangingIrregularYoAndPronominalVerbs() {
        Set<String> presentVerbs = CURRICULUM.lessons().stream()
                .filter(l -> l.tenses().contains(Tense.PRESENT_INDICATIVE))
                .flatMap(l -> l.verbs().stream()).collect(Collectors.toSet());
        assertThat(presentVerbs).contains("hablar", "comer", "vivir")   // regular
                .contains("pensar", "poder", "pedir")                     // stem-changing
                .contains("hacer", "poner", "conocer")                    // irregular yo
                .contains("levantarse", "ducharse");                      // pronominal
    }

    @Test
    void pluralPersonsIncludeVosotros() {
        CURRICULUM.lessons().forEach(l -> l.grammar().forEach(g -> {
            if (g.persons().contains(Person.NOSOTROS) || g.persons().contains(Person.ELLOS)) {
                assertThat(g.persons()).as(l.id() + " " + g.tense()).contains(Person.VOSOTROS);
            }
        }));
    }

    @Test
    void everyTenseUsedHasCues() {
        CURRICULUM.lessons().forEach(l -> l.tenses().forEach(t ->
                assertThat(CURRICULUM.cues(t)).as(l.id() + " " + t).isNotEmpty()));
    }

    @Test
    void imperativeWithAllPersonsLeavesOutYo() {
        assertThat(CURRICULUM.lessons()).flatExtracting(Lesson::grammar)
                .filteredOn(g -> g.tense().name().startsWith("IMPERATIVE"))
                .allSatisfy(g -> assertThat(g.persons()).doesNotContain(Person.YO));
    }
}
