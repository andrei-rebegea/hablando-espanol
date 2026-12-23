package dev.hablandoespanol.review.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.Sentence;
import dev.hablandoespanol.drills.DrillService.Sourced;
import dev.hablandoespanol.drills.Outcome;
import dev.hablandoespanol.progress.RecordedAnswer;
import dev.hablandoespanol.review.TroubleVerb;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static dev.hablandoespanol.conjugation.Person.VOSOTROS;
import static dev.hablandoespanol.conjugation.Person.YO;
import static dev.hablandoespanol.drills.Outcome.ACCENT_ONLY;
import static dev.hablandoespanol.drills.Outcome.CORRECT;
import static dev.hablandoespanol.drills.Outcome.OTHER_FORM;
import static dev.hablandoespanol.drills.Outcome.WRONG;
import static org.assertj.core.api.Assertions.assertThat;

class ReviewPlanTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final LocalDate DAY = LocalDate.of(2026, 12, 21);

    private final List<RecordedAnswer> answers = new ArrayList<>();

    private static Sentence sentence(String verb, Person person) {
        return new Sentence(verb, Tense.PRESENT_INDICATIVE, person, "Hoy ", ".", "Azi.", false);
    }

    private static LessonSentences sentences() {
        List<Sentence> list = new ArrayList<>();
        for (Person p : Person.values()) {
            for (String verb : List.of("ser", "ir", "dar")) {
                list.add(sentence(verb, p));
            }
        }
        var themed = new LessonSentences.Themed("Tema", list);
        return new LessonSentences(Map.of("l1", themed, "l2", themed, "l3", themed));
    }

    private ReviewPlanTest answer(int day, String lesson, String verb, Person person, Outcome outcome) {
        var at = DAY.plusDays(day).atTime(LocalTime.of(23, 30)).atZone(ZONE).toInstant().plusSeconds(answers.size());
        answers.add(new RecordedAnswer(null, 1, lesson, 1, verb, Tense.PRESENT_INDICATIVE, person, "x", outcome, "y", at));
        return this;
    }

    private ReviewPlan plan(boolean castilian) {
        return ReviewPlan.of(answers, sentences(), castilian, ZONE);
    }

    private int due(int day) {
        return plan(true).overview(DAY.plusDays(day)).due();
    }

    private List<String> verbs(int day) {
        return plan(true).pick(DAY.plusDays(day), 15, new Random(1)).stream().map(s -> s.sentence().verb()).toList();
    }

    @Test
    void nothingAnsweredYet() {
        var overview = plan(true).overview(DAY);
        assertThat(overview.started()).isFalse();
        assertThat(overview.due()).isZero();
        assertThat(overview.nextDate()).isNull();
    }

    @Test
    void missedFormIsDueTheNextDay() {
        answer(0, "l1", "ir", VOSOTROS, WRONG);
        assertThat(due(0)).isZero();
        assertThat(plan(true).overview(DAY).nextDate()).isEqualTo(DAY.plusDays(1));
        assertThat(plan(true).overview(DAY).nextCount()).isEqualTo(1);
        assertThat(due(1)).isEqualTo(1);
    }

    @Test
    void rememberedFormComesBackLaterEachTime() {
        answer(0, "l1", "ir", YO, CORRECT);
        assertThat(due(1)).isZero();
        assertThat(due(2)).isEqualTo(1);
        answer(2, "l1", "ser", YO, CORRECT);
        assertThat(due(2)).isZero();
        assertThat(due(12)).isZero();
        assertThat(due(13)).isEqualTo(1);
    }

    @Test
    void missedVerbIsAskedUntilItIsLearned() {
        answer(0, "l1", "ser", YO, CORRECT).answer(0, "l1", "ir", YO, OTHER_FORM);
        assertThat(verbs(1)).containsExactly("ir");
        assertThat(plan(true).overview(DAY).troubles())
                .containsExactly(new TroubleVerb("l1", "ir", Tense.PRESENT_INDICATIVE, YO, 1, 1));

        answer(1, "l1", "ir", YO, CORRECT);
        assertThat(plan(true).overview(DAY).troubles()).isEmpty();
    }

    @Test
    void everyMissedVerbIsAsked() {
        answer(0, "l1", "ser", YO, WRONG).answer(0, "l1", "ir", YO, WRONG).answer(0, "l1", "dar", YO, ACCENT_ONLY);
        assertThat(due(1)).isEqualTo(2);
        assertThat(verbs(1)).containsExactlyInAnyOrder("ser", "ir");
    }

    @Test
    void withoutMissedVerbsTheOneAskedLongestAgo() {
        answer(0, "l1", "ser", YO, CORRECT).answer(0, "l1", "ir", YO, CORRECT);
        assertThat(verbs(5)).containsExactly("dar");
        answer(5, "l1", "dar", YO, CORRECT);
        assertThat(verbs(100)).containsExactly("ser");
    }

    @Test
    void castilianOptionOff() {
        answer(0, "l1", "ir", VOSOTROS, WRONG).answer(0, "l1", "ir", YO, WRONG);
        assertThat(due(1)).isEqualTo(2);
        assertThat(plan(false).overview(DAY.plusDays(1)).due()).isEqualTo(1);
        assertThat(plan(false).overview(DAY.plusDays(1)).troubles()).extracting(TroubleVerb::person)
                .containsExactly(YO);
    }

    @Test
    void mostLikelyForgottenFirstUpToTheLimit() {
        for (Person p : Person.values()) {
            answer(0, "l1", "ir", p, CORRECT).answer(0, "l2", "ir", p, CORRECT).answer(0, "l3", "ir", p, WRONG);
        }
        assertThat(due(3)).isEqualTo(18);
        List<Sourced> picked = plan(true).pick(DAY.plusDays(3), 15, new Random(1));
        assertThat(picked).hasSize(15).doesNotHaveDuplicates();
        assertThat(picked.stream().filter(s -> s.lessonId().equals("l3"))).hasSize(6);
    }
}
