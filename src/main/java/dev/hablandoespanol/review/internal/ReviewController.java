package dev.hablandoespanol.review.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.drills.DrillAttempt;
import dev.hablandoespanol.drills.DrillService;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.review.Reviews;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

/** The daily review, which works like a drill, and the overview with the next date and the verbs to watch. */
@Controller
class ReviewController {

    private static final String ATTEMPT = ReviewController.class.getName() + ".attempt";

    private final CurrentProfile current;
    private final Curriculum curriculum;
    private final Reviews reviews;
    private final DrillService drills;
    private final Clock clock;

    ReviewController(CurrentProfile current, Curriculum curriculum, Reviews reviews, DrillService drills,
                     Clock clock) {
        this.current = current;
        this.curriculum = curriculum;
        this.reviews = reviews;
        this.drills = drills;
        this.clock = clock;
    }

    @GetMapping("/review")
    String review(HttpSession session, Model model) {
        Profile profile = current.require();
        Optional<DrillAttempt> attempt = unfinished(session, profile).or(() -> reviews.start(profile));
        if (attempt.isEmpty()) {
            return "redirect:/review/overview";
        }
        session.setAttribute(ATTEMPT, attempt.get());
        return show(model, attempt.get(), "review/review");
    }

    @PostMapping("/review/answer")
    String answer(@RequestParam(defaultValue = "") String answer,
                  @RequestHeader(name = "HX-Request", required = false) String htmx, HttpSession session,
                  Model model) {
        Optional<DrillAttempt> attempt = unfinished(session, current.require());
        if (attempt.isEmpty()) {
            return "redirect:/review";
        }
        drills.answer(attempt.get(), answer);
        return htmx == null ? "redirect:/review" : show(model, attempt.get(), "drills/drill :: drill");
    }

    @GetMapping("/review/overview")
    String overview(Model model) {
        model.addAttribute("review", reviews.overview(current.require()));
        model.addAttribute("curriculum", curriculum);
        return "review/overview";
    }

    /** Today's unfinished review of this profile. One left from another day is dropped: more may be due by now. */
    private Optional<DrillAttempt> unfinished(HttpSession session, Profile profile) {
        return session.getAttribute(ATTEMPT) instanceof DrillAttempt a && a.profileId() == profile.id()
                && !a.finished()
                && a.startedAt().atZone(clock.getZone()).toLocalDate().equals(LocalDate.now(clock))
                ? Optional.of(a) : Optional.empty();
    }

    private static String show(Model model, DrillAttempt attempt, String view) {
        model.addAttribute("attempt", attempt);
        model.addAttribute("answerUrl", "/review/answer");
        return view;
    }
}
