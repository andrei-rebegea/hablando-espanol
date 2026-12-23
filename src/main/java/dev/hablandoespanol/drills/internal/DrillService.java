package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.drills.AnswerChecked;
import dev.hablandoespanol.drills.CheckResult;
import dev.hablandoespanol.drills.DrillFinished;
import dev.hablandoespanol.drills.DrillItem;
import dev.hablandoespanol.drills.Outcome;
import dev.hablandoespanol.profile.Profile;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.random.RandomGenerator;

/**
 * Starts drill attempts and checks answers. Events are published inside a transaction so that the Spring
 * Modulith event registry stores them and module listeners receive them after commit.
 */
@Service
class DrillService {

    private final DrillGenerator generator;
    private final AnswerChecker checker;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    DrillService(DrillGenerator generator, AnswerChecker checker, ApplicationEventPublisher events, Clock clock) {
        this.generator = generator;
        this.checker = checker;
        this.events = events;
        this.clock = clock;
    }

    DrillAttempt start(Lesson lesson, Profile profile) {
        var drill = generator.generate(lesson.id(), profile.castilian(), RandomGenerator.getDefault());
        return new DrillAttempt(profile.id(), drill, now());
    }

    @Transactional
    CheckResult answer(DrillAttempt attempt, String answer) {
        DrillItem item = attempt.current();
        CheckResult result = checker.check(item, answer == null ? "" : answer);
        attempt.record(result);
        Instant now = now();
        events.publishEvent(new AnswerChecked(attempt.profileId(), attempt.lessonId(), item.number(), item.verb(),
                item.tense(), item.person(), result.answer(), result.outcome(), result.expected(), now));
        if (attempt.finished()) {
            events.publishEvent(new DrillFinished(attempt.profileId(), attempt.lessonId(), attempt.startedAt(), now,
                    attempt.count(Outcome.CORRECT), attempt.count(Outcome.ACCENT_ONLY),
                    attempt.count(Outcome.OTHER_FORM), attempt.count(Outcome.WRONG)));
        }
        return result;
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
