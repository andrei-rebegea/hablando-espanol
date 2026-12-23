package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.drills.AnswerChecked;
import dev.hablandoespanol.drills.DrillAttempt;
import dev.hablandoespanol.drills.DrillFinished;
import dev.hablandoespanol.drills.DrillItem;
import dev.hablandoespanol.drills.DrillService;
import dev.hablandoespanol.drills.Outcome;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.ApplicationModuleTest.BootstrapMode;
import org.springframework.modulith.test.Scenario;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The drills module on its own, with its direct dependencies (plus {@code dele}, which the curriculum bean needs):
 * what it publishes when a drill is answered.
 */
@ApplicationModuleTest(mode = BootstrapMode.DIRECT_DEPENDENCIES, extraIncludes = "dele")
@Import(TestcontainersConfiguration.class)
class DrillEventsTest {

    @Autowired
    DrillService drills;

    @Autowired
    Curriculum curriculum;

    private final ConjugationEngine engine = new ConjugationEngine();

    private final Profile profile = new Profile(42L, "Test", CefrLevel.A2, CefrLevel.B2, LocalDate.of(2027, 12, 31),
            true, Instant.now());

    @Test
    void answeringPublishesAnswerChecked(Scenario scenario) {
        DrillAttempt attempt = drills.start(curriculum.lesson("a2-01").orElseThrow(), profile);
        DrillItem item = attempt.current();
        scenario.stimulate(() -> drills.answer(attempt, engine.form(item.verb(), item.tense(), item.person()).text()))
                .andWaitForEventOfType(AnswerChecked.class)
                .toArriveAndVerify(e -> {
                    assertThat(e.profileId()).isEqualTo(42L);
                    assertThat(e.lessonId()).isEqualTo("a2-01");
                    assertThat(e.verb()).isEqualTo(item.verb());
                    assertThat(e.outcome()).isEqualTo(Outcome.CORRECT);
                });
    }

    @Test
    void theLastAnswerPublishesDrillFinished(Scenario scenario) {
        DrillAttempt attempt = drills.start(curriculum.lesson("a2-01").orElseThrow(), profile);
        for (int i = 0; i < 14; i++) {
            drills.answer(attempt, "xyz");
        }
        scenario.stimulate(() -> drills.answer(attempt, "xyz"))
                .andWaitForEventOfType(DrillFinished.class)
                .toArriveAndVerify(e -> {
                    assertThat(e.lessonId()).isEqualTo("a2-01");
                    assertThat(e.wrong()).isEqualTo(15);
                    assertThat(e.finishedAt()).isAfterOrEqualTo(e.startedAt());
                });
        assertThat(attempt.finished()).isTrue();
    }
}
