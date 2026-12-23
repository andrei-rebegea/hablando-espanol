package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.LessonExplanations;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.drills.DrillAttempt;
import dev.hablandoespanol.drills.DrillService;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/**
 * The drill page of a lesson. Answers are posted with htmx, which swaps the drill block in place; without
 * JavaScript the form posts normally and the page is shown again.
 */
@Controller
class DrillController {

    private final Curriculum curriculum;
    private final LessonExplanations explanations;
    private final LessonSentences sentences;
    private final CurrentProfile current;
    private final DrillAttempts attempts;
    private final DrillService drills;

    DrillController(Curriculum curriculum, LessonExplanations explanations, LessonSentences sentences,
                    CurrentProfile current, DrillAttempts attempts, DrillService drills) {
        this.curriculum = curriculum;
        this.explanations = explanations;
        this.sentences = sentences;
        this.current = current;
        this.attempts = attempts;
        this.drills = drills;
    }

    @GetMapping("/lessons/{lessonId}/drill")
    String drill(@PathVariable String lessonId, @RequestParam(defaultValue = "false") boolean again, Model model) {
        Lesson lesson = lesson(lessonId);
        Profile profile = current.require();
        DrillAttempt attempt = attempts.find(lessonId, profile.id())
                .filter(a -> !again && !a.finished())
                .orElseGet(() -> {
                    DrillAttempt started = drills.start(lesson, profile);
                    attempts.store(started);
                    return started;
                });
        model.addAttribute("explanation", explanations.of(lessonId, profile.castilian()));
        model.addAttribute("theme", sentences.theme(lessonId));
        return show(model, lesson, attempt, "drills/drill");
    }

    @PostMapping("/lessons/{lessonId}/drill/answer")
    String answer(@PathVariable String lessonId, @RequestParam(defaultValue = "") String answer,
                  @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        Lesson lesson = lesson(lessonId);
        Profile profile = current.require();
        var attempt = attempts.find(lessonId, profile.id()).filter(a -> !a.finished());
        if (attempt.isEmpty()) {
            return "redirect:/lessons/" + lessonId + "/drill";
        }
        drills.answer(attempt.get(), answer);
        if (htmx == null) {
            return "redirect:/lessons/" + lessonId + "/drill";
        }
        return show(model, lesson, attempt.get(), "drills/drill :: drill");
    }

    private Lesson lesson(String id) {
        return curriculum.lesson(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static String show(Model model, Lesson lesson, DrillAttempt attempt, String view) {
        model.addAttribute("lesson", lesson);
        model.addAttribute("attempt", attempt);
        model.addAttribute("answerUrl", "/lessons/" + lesson.id() + "/drill/answer");
        model.addAttribute("againUrl", "/lessons/" + lesson.id() + "/drill?again=true");
        return view;
    }
}
