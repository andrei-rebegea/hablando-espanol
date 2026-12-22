package dev.hablandoespanol.profile;

import java.util.Optional;

/**
 * Who is learning in the current request. Today the choice is kept in the HTTP session and made on the
 * "who is learning today?" screen; a later login can provide another implementation without changing callers.
 */
public interface CurrentProfile {

    /** The current profile, or empty when none was chosen (or it was deleted since). */
    Optional<Profile> get();

    /**
     * @throws NoCurrentProfileException when no profile was chosen
     */
    default Profile require() {
        return get().orElseThrow(NoCurrentProfileException::new);
    }

    /**
     * Makes a profile the current one for the rest of the session.
     *
     * @throws ProfileNotFoundException when the profile does not exist
     */
    void choose(long profileId);

    /** Forgets the current profile. */
    void clear();
}
