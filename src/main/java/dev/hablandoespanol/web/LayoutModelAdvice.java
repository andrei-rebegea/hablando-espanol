package dev.hablandoespanol.web;

import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Adds what the shared layout needs (the current profile, if any) to every page. */
@ControllerAdvice
class LayoutModelAdvice {

    private final CurrentProfile current;

    LayoutModelAdvice(CurrentProfile current) {
        this.current = current;
    }

    @ModelAttribute("currentProfile")
    Profile currentProfile() {
        return current.get().orElse(null);
    }
}
