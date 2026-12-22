package dev.hablandoespanol.progress.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.progress.LearningProgress;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The statistics page of the current profile. */
@Controller
class ProgressController {

    private final CurrentProfile current;
    private final LearningProgress progress;
    private final Curriculum curriculum;

    ProgressController(CurrentProfile current, LearningProgress progress, Curriculum curriculum) {
        this.current = current;
        this.progress = progress;
        this.curriculum = curriculum;
    }

    @GetMapping("/progress")
    String statistics(Model model) {
        Profile profile = current.require();
        model.addAttribute("profile", profile);
        model.addAttribute("stats", progress.statistics(profile));
        model.addAttribute("suggestedLevel", suggestedLevel(profile));
        return "progress/statistics";
    }

    /** The next level when every lesson of the current level is finished, otherwise {@code null}. */
    private CefrLevel suggestedLevel(Profile profile) {
        CefrLevel level = profile.currentLevel();
        if (level == CefrLevel.C1 || !curriculum.levelCompleted(level, progress.finishedLessonIds(profile.id()))) {
            return null;
        }
        return CefrLevel.values()[level.ordinal() + 1];
    }
}
