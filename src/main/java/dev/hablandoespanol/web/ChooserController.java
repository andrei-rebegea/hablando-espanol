package dev.hablandoespanol.web;

import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.ProfileNotFoundException;
import dev.hablandoespanol.profile.ProfileService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/** The "who is learning today?" screen. */
@Controller
class ChooserController {

    private final ProfileService profiles;
    private final CurrentProfile current;

    ChooserController(ProfileService profiles, CurrentProfile current) {
        this.profiles = profiles;
        this.current = current;
    }

    @GetMapping("/")
    String chooser(Model model) {
        if (!profiles.anyExists()) {
            return "redirect:/profiles/new";
        }
        model.addAttribute("profiles", profiles.all());
        return "chooser";
    }

    @PostMapping("/choose/{id}")
    String choose(@PathVariable long id) {
        current.choose(id);
        return "redirect:/lessons";
    }

    /** A profile deleted meanwhile (for example in another tab): show the chooser again. */
    @ExceptionHandler(ProfileNotFoundException.class)
    String unknownProfile() {
        return "redirect:/";
    }
}
