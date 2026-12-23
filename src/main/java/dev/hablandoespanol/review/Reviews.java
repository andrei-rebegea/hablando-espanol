package dev.hablandoespanol.review;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.drills.DrillAttempt;
import dev.hablandoespanol.drills.DrillService;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.progress.LearningProgress;
import dev.hablandoespanol.review.internal.ReviewPlan;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** What a profile has to review. Computed from its recorded answers each time; nothing is stored. */
@Service
public class Reviews {

    /** The most exercises in one review. */
    public static final int MAX_ITEMS = 15;

    private final LearningProgress progress;
    private final Curriculum curriculum;
    private final LessonSentences sentences;
    private final DrillService drills;
    private final Clock clock;

    Reviews(LearningProgress progress, Curriculum curriculum, LessonSentences sentences, DrillService drills,
            Clock clock) {
        this.progress = progress;
        this.curriculum = curriculum;
        this.sentences = sentences;
        this.drills = drills;
        this.clock = clock;
    }

    public ReviewOverview overview(Profile profile) {
        return plan(profile).overview(LocalDate.now(clock));
    }

    /** Starts a review of what is due today; empty when nothing is. */
    public Optional<DrillAttempt> start(Profile profile) {
        var due = plan(profile).pick(LocalDate.now(clock), MAX_ITEMS, RandomGenerator.getDefault());
        return due.isEmpty() ? Optional.empty() : Optional.of(drills.startReview(due, profile));
    }

    private ReviewPlan plan(Profile profile) {
        var answers = progress.answers(profile.id()).stream()
                .filter(a -> curriculum.lesson(a.lessonId()).isPresent()).toList();
        return ReviewPlan.of(answers, sentences, profile.castilian(), clock.getZone());
    }
}
