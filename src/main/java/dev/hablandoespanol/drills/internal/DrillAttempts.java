package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.drills.DrillAttempt;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** The drill attempt of the current HTTP session (at most one; starting another replaces it). */
@Component
class DrillAttempts {

    private static final String ATTRIBUTE = DrillAttempts.class.getName() + ".attempt";

    private final HttpSession session;

    /** {@code session} is a proxy to the session of the current request. */
    DrillAttempts(HttpSession session) {
        this.session = session;
    }

    /** The attempt in this session for the lesson and profile, if any. */
    Optional<DrillAttempt> find(String lessonId, long profileId) {
        return session.getAttribute(ATTRIBUTE) instanceof DrillAttempt a
                && a.lessonId().equals(lessonId) && a.profileId() == profileId
                ? Optional.of(a) : Optional.empty();
    }

    void store(DrillAttempt attempt) {
        session.setAttribute(ATTRIBUTE, attempt);
    }
}
