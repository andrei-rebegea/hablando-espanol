package dev.hablandoespanol.profile;

/** Thrown when no profile has the given id. */
public class ProfileNotFoundException extends RuntimeException {
    public ProfileNotFoundException(long id) {
        super("No profile with id " + id);
    }
}
