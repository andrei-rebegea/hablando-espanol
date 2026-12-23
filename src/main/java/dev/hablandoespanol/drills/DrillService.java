package dev.hablandoespanol.drills;

import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.Sentence;
import dev.hablandoespanol.drills.internal.AnswerChecker;
import dev.hablandoespanol.drills.internal.DrillGenerator;
import dev.hablandoespanol.profile.Profile;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Starts drill attempts and checks answers. Events are published inside a transaction so that the Spring
 * Modulith event registry stores them and module listeners receive them after commit.
 */
@Service
public class DrillService {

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

    /** Starts the drill of a lesson. */
    public DrillAttempt start(Lesson lesson, Profile profile) {
        var drill = generator.generate(lesson.id(), profile.castilian(), RandomGenerator.getDefault());
        return new DrillAttempt(profile.id(), drill, now());
    }

    /** Starts a review: items from any lessons. Finishing it does not finish a lesson. */
    public DrillAttempt startReview(List<Sourced> sentences, Profile profile) {
        List<DrillItem> items = new ArrayList<>(sentences.size());
        for (Sourced s : sentences) {
            items.add(DrillItem.of(items.size() + 1, s.lessonId(), s.sentence()));
        }
        return new DrillAttempt(profile.id(), Drill.review(items), now());
    }

    /** A sentence and the lesson it comes from. */
    public record Sourced(String lessonId, Sentence sentence) {
    }

    /** Checks the answer to the current item and publishes the events. */
    @Transactional
    public CheckResult answer(DrillAttempt attempt, String answer) {
        DrillItem item = attempt.current();
        CheckResult result = checker.check(item, answer == null ? "" : answer);
        attempt.record(result);
        Instant now = now();
        events.publishEvent(new AnswerChecked(attempt.profileId(), item.lessonId(), item.number(), item.verb(),
                item.tense(), item.person(), result.answer(), result.outcome(), result.expected(), now));
        if (attempt.finished() && !attempt.drill().isReview()) {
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
