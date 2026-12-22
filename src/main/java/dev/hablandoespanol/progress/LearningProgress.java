package dev.hablandoespanol.progress;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.progress.internal.LessonSessionRepository;
import dev.hablandoespanol.progress.internal.ProgressCalculator;
import dev.hablandoespanol.progress.internal.RecordedAnswerRepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** What a profile has practised, and the statistics built from it. */
@Service
@EnableConfigurationProperties(LevelHours.class)
public class LearningProgress {

    private final LessonSessionRepository sessions;
    private final RecordedAnswerRepository answers;
    private final ProgressCalculator calculator;
    private final Clock clock;

    LearningProgress(LessonSessionRepository sessions, RecordedAnswerRepository answers, Curriculum curriculum,
                     DeleStructure dele, LevelHours hours, Clock clock) {
        this.sessions = sessions;
        this.answers = answers;
        this.calculator = new ProgressCalculator(curriculum, dele, hours);
        this.clock = clock;
    }

    /** The ids of the lessons the profile has finished at least once. */
    public Set<String> finishedLessonIds(long profileId) {
        return sessions.findByProfile(profileId).stream().map(LessonSession::lessonId).collect(Collectors.toSet());
    }

    /** Finished sessions, oldest first. */
    public List<LessonSession> sessions(long profileId) {
        return sessions.findByProfile(profileId);
    }

    /** Recorded answers, oldest first. */
    public List<RecordedAnswer> answers(long profileId) {
        return answers.findByProfile(profileId);
    }

    public ProgressStatistics statistics(Profile profile) {
        return calculator.compute(profile, sessions.findByProfile(profile.id()), LocalDate.now(clock),
                clock.getZone());
    }
}
