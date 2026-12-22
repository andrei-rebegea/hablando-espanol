package dev.hablandoespanol.progress.internal;

import dev.hablandoespanol.drills.AnswerChecked;
import dev.hablandoespanol.drills.DrillFinished;
import dev.hablandoespanol.profile.ProfileDeleted;
import dev.hablandoespanol.progress.LessonSession;
import dev.hablandoespanol.progress.RecordedAnswer;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Records what the drills module reports. The listeners run after the publishing transaction commits, in their
 * own transaction; the Modulith event registry keeps any event whose listener failed. There is no
 * {@code @EnableAsync}, so they run before the response is sent and the next page already shows the result.
 */
@Component
class ProgressRecorder {

    static final int MAX_ANSWER_LENGTH = 100;

    private final LessonSessionRepository sessions;
    private final RecordedAnswerRepository answers;

    ProgressRecorder(LessonSessionRepository sessions, RecordedAnswerRepository answers) {
        this.sessions = sessions;
        this.answers = answers;
    }

    @ApplicationModuleListener
    void on(DrillFinished e) {
        sessions.save(new LessonSession(null, e.profileId(), e.lessonId(), e.startedAt(), e.finishedAt(),
                e.correct(), e.accentOnly(), e.otherForm(), e.wrong()));
    }

    @ApplicationModuleListener
    void on(AnswerChecked e) {
        String answer = e.answer().strip();
        if (answer.length() > MAX_ANSWER_LENGTH) {
            answer = answer.substring(0, MAX_ANSWER_LENGTH);
        }
        answers.save(new RecordedAnswer(null, e.profileId(), e.lessonId(), e.itemNumber(), e.verb(), e.tense(),
                e.person(), answer, e.outcome(), e.expected(), e.answeredAt()));
    }

    /** The database already deleted the rows (ON DELETE CASCADE); this keeps the module correct on its own. */
    @ApplicationModuleListener
    void on(ProfileDeleted e) {
        answers.deleteByProfile(e.profileId());
        sessions.deleteByProfile(e.profileId());
    }
}
