package dev.hablandoespanol.profile.internal;

import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileNotFoundException;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** {@link CurrentProfile} kept in the HTTP session (no password: profiles are chosen from a list). */
@Component
class SessionCurrentProfile implements CurrentProfile {

    static final String ATTRIBUTE = SessionCurrentProfile.class.getName() + ".profileId";

    private final HttpSession session;
    private final ProfileRepository profiles;

    /** {@code session} is a proxy to the session of the current request. */
    SessionCurrentProfile(HttpSession session, ProfileRepository profiles) {
        this.session = session;
        this.profiles = profiles;
    }

    @Override
    public Optional<Profile> get() {
        if (!(session.getAttribute(ATTRIBUTE) instanceof Long id)) {
            return Optional.empty();
        }
        Optional<Profile> profile = profiles.findById(id);
        if (profile.isEmpty()) {
            session.removeAttribute(ATTRIBUTE);
        }
        return profile;
    }

    @Override
    public void choose(long profileId) {
        if (!profiles.existsById(profileId)) {
            throw new ProfileNotFoundException(profileId);
        }
        session.setAttribute(ATTRIBUTE, profileId);
    }

    @Override
    public void clear() {
        session.removeAttribute(ATTRIBUTE);
    }
}
