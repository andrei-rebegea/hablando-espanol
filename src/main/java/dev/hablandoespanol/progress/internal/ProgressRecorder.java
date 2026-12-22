package dev.hablandoespanol.progress.internal;

import dev.hablandoespanol.drills.AnswerChecked;
import dev.hablandoespanol.drills.DrillFinished;
import dev.hablandoespanol.profile.ProfileDeleted;
import dev.hablandoespanol.progress.LessonSession;
import dev.hablandoespanol.progress.RecordedAnswer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Records what the drills module reports. The listeners run after the publishing transaction commits, in their
 * own transaction, and the Modulith event registry keeps any event whose listener failed. They are
 * {@code @ApplicationModuleListener} without {@code @Async}: synchronous, so the page shown after a finished drill
 * already includes the recorded session (Spring Modulith would otherwise run module listeners asynchronously).
 */
@Component
class ProgressRecorder {

    static final int MAX_ANSWER_LENGTH = 100;

    /** After commit, in a new transaction, in the publishing thread. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @interface SynchronousModuleListener {
    }

    private final LessonSessionRepository sessions;
    private final RecordedAnswerRepository answers;

    ProgressRecorder(LessonSessionRepository sessions, RecordedAnswerRepository answers) {
        this.sessions = sessions;
        this.answers = answers;
    }

    @SynchronousModuleListener
    void on(DrillFinished e) {
        sessions.save(new LessonSession(null, e.profileId(), e.lessonId(), e.startedAt(), e.finishedAt(),
                e.correct(), e.accentOnly(), e.otherForm(), e.wrong()));
    }

    @SynchronousModuleListener
    void on(AnswerChecked e) {
        String answer = e.answer().strip();
        if (answer.length() > MAX_ANSWER_LENGTH) {
            answer = answer.substring(0, MAX_ANSWER_LENGTH);
        }
        answers.save(new RecordedAnswer(null, e.profileId(), e.lessonId(), e.itemNumber(), e.verb(), e.tense(),
                e.person(), answer, e.outcome(), e.expected(), e.answeredAt()));
    }

    /** The database already deleted the rows (ON DELETE CASCADE); this keeps the module correct on its own. */
    @SynchronousModuleListener
    void on(ProfileDeleted e) {
        answers.deleteByProfile(e.profileId());
        sessions.deleteByProfile(e.profileId());
    }
}
