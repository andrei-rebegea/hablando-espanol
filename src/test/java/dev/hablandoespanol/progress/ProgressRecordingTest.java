package dev.hablandoespanol.progress;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.drills.AnswerChecked;
import dev.hablandoespanol.drills.DrillFinished;
import dev.hablandoespanol.drills.Outcome;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileDraft;
import dev.hablandoespanol.profile.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.ApplicationModuleTest.BootstrapMode;
import org.springframework.modulith.test.Scenario;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Recording of drill events, against PostgreSQL, with Spring Modulith scenarios. */
@ApplicationModuleTest(mode = BootstrapMode.DIRECT_DEPENDENCIES, extraIncludes = {"conjugation", "profile"})
@Import(TestcontainersConfiguration.class)
class ProgressRecordingTest {

    private static final Instant MONDAY = Instant.parse("2026-12-21T17:00:00Z");
    private static final Instant TUESDAY = Instant.parse("2026-12-22T17:00:00Z");

    @Autowired
    LearningProgress progress;

    @Autowired
    ProfileService profiles;

    @Autowired
    JdbcTemplate jdbc;

    private Profile andrei;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM profile");
        andrei = profile("Andrei");
    }

    private Profile profile(String name) {
        return profiles.create(new ProfileDraft(name, CefrLevel.A2, CefrLevel.B2, LocalDate.of(2027, 12, 31), true));
    }

    private static DrillFinished finished(long profileId, Instant at) {
        return new DrillFinished(profileId, "a2-15", at.minusSeconds(1800), at, 12, 1, 1, 1);
    }

    @Test
    void lessonFinishedTwice(Scenario scenario) {
        scenario.publish(finished(andrei.id(), MONDAY))
                .andWaitForStateChange(() -> progress.sessions(andrei.id()).size(), n -> n == 1);
        scenario.publish(finished(andrei.id(), TUESDAY))
                .andWaitForStateChange(() -> progress.sessions(andrei.id()), list -> list.size() == 2)
                .andVerify(list -> {
                    assertThat(list).extracting(LessonSession::lessonId).containsExactly("a2-15", "a2-15");
                    assertThat(list).extracting(LessonSession::finishedAt).containsExactly(MONDAY, TUESDAY);
                    assertThat(list.getFirst().correct()).isEqualTo(12);
                });
        assertThat(progress.finishedLessonIds(andrei.id())).containsExactly("a2-15");
    }

    @Test
    void answerRecorded(Scenario scenario) {
        var event = new AnswerChecked(andrei.id(), "a2-15", 3, "ir", Tense.PRETERITE, Person.VOSOTROS, " fuiste ",
                Outcome.OTHER_FORM, "fuisteis", TUESDAY);
        scenario.publish(event)
                .andWaitForStateChange(() -> progress.answers(andrei.id()), list -> !list.isEmpty())
                .andVerify(list -> assertThat(list).singleElement().satisfies(a -> {
                    assertThat(a.lessonId()).isEqualTo("a2-15");
                    assertThat(a.verb()).isEqualTo("ir");
                    assertThat(a.tense()).isEqualTo(Tense.PRETERITE);
                    assertThat(a.person()).isEqualTo(Person.VOSOTROS);
                    assertThat(a.answer()).isEqualTo("fuiste");
                    assertThat(a.outcome()).isEqualTo(Outcome.OTHER_FORM);
                    assertThat(a.expected()).isEqualTo("fuisteis");
                    assertThat(a.answeredAt()).isEqualTo(TUESDAY);
                }));
    }

    @Test
    void deletingOneOfTwoProfilesWithProgress(Scenario scenario) {
        Profile maria = profile("Maria");
        scenario.publish(finished(andrei.id(), MONDAY))
                .andWaitForStateChange(() -> progress.sessions(andrei.id()).size(), n -> n == 1);
        scenario.publish(finished(maria.id(), MONDAY))
                .andWaitForStateChange(() -> progress.sessions(maria.id()).size(), n -> n == 1);
        scenario.publish(new AnswerChecked(maria.id(), "a2-15", 1, "ser", Tense.PRETERITE, Person.YO, "fui",
                        Outcome.CORRECT, "fui", MONDAY))
                .andWaitForStateChange(() -> progress.answers(maria.id()).size(), n -> n == 1);

        scenario.stimulate(() -> profiles.delete(maria.id()))
                .andWaitForStateChange(() -> progress.sessions(maria.id()).isEmpty()
                        && progress.answers(maria.id()).isEmpty());
        assertThat(profiles.find(maria.id())).isEmpty();
        assertThat(profiles.find(andrei.id())).isPresent();
        assertThat(progress.sessions(andrei.id())).hasSize(1);
    }

    @Test
    void raisingTheCurrentLevelKeepsProgress(Scenario scenario) {
        scenario.publish(finished(andrei.id(), MONDAY))
                .andWaitForStateChange(() -> progress.sessions(andrei.id()).size(), n -> n == 1);
        profiles.update(andrei.id(), new ProfileDraft("Andrei", CefrLevel.B1, CefrLevel.B2,
                LocalDate.of(2027, 12, 31), true));
        assertThat(progress.sessions(andrei.id())).hasSize(1);
    }

    @Test
    void separateStatistics(Scenario scenario) {
        Profile maria = profile("Maria");
        Instant now = Instant.now();
        for (int i = 0; i < 3; i++) {
            int expected = i + 1;
            scenario.publish(finished(andrei.id(), now))
                    .andWaitForStateChange(() -> progress.sessions(andrei.id()).size(), n -> n == expected);
        }
        assertThat(progress.statistics(andrei).lessonsToday()).isEqualTo(3);
        assertThat(progress.statistics(maria).lessonsToday()).isZero();
        assertThat(progress.statistics(maria).totalSessions()).isZero();
    }
}
