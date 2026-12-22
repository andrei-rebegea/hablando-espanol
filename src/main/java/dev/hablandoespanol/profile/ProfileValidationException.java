package dev.hablandoespanol.profile;

import java.util.List;

/** Thrown when a profile draft is not valid; nothing was saved. */
public class ProfileValidationException extends RuntimeException {

    private final List<ProfileError> errors;

    public ProfileValidationException(List<ProfileError> errors) {
        super("Invalid profile: " + errors);
        this.errors = List.copyOf(errors);
    }

    public List<ProfileError> errors() {
        return errors;
    }
}
