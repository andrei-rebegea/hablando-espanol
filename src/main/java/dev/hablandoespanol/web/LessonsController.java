package dev.hablandoespanol.web;

import dev.hablandoespanol.profile.CurrentProfile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The lessons page of the current profile. Its lesson list is added with the curriculum and progress. */
@Controller
class LessonsController {

    private final CurrentProfile current;

    LessonsController(CurrentProfile current) {
        this.current = current;
    }

    @GetMapping("/lessons")
    String lessons(Model model) {
        model.addAttribute("profile", current.require());
        return "lessons";
    }
}
