package dev.hablandoespanol.web;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.StartingPoint;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.progress.LearningProgress;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The lessons page: the next lesson, every lesson grouped by level (finished ones can be repeated), and the
 * suggestion to raise the level when all lessons of the current level are finished. Combines progress (finished
 * lessons) and the curriculum (next lesson), so curriculum never depends on progress.
 */
@Controller
class LessonsController {

    private final CurrentProfile current;
    private final Curriculum curriculum;
    private final LearningProgress progress;

    LessonsController(CurrentProfile current, Curriculum curriculum, LearningProgress progress) {
        this.current = current;
        this.curriculum = curriculum;
        this.progress = progress;
    }

    @GetMapping("/lessons")
    String lessons(Model model) {
        Profile profile = current.require();
        CefrLevel level = profile.currentLevel();
        Set<String> finished = progress.finishedLessonIds(profile.id());

        Map<CefrLevel, List<Lesson>> byLevel = new LinkedHashMap<>();
        curriculum.lessons().forEach(l -> byLevel.computeIfAbsent(l.level(), k -> new java.util.ArrayList<>()).add(l));

        StartingPoint start = curriculum.startingPoint(level);
        boolean completed = curriculum.levelCompleted(level, finished);
        model.addAttribute("profile", profile);
        model.addAttribute("availability", start.availability().name());
        model.addAttribute("nextLesson", curriculum.nextLesson(level, finished).orElse(null));
        model.addAttribute("lessonsByLevel", byLevel);
        model.addAttribute("finished", finished);
        model.addAttribute("suggestedLevel", completed && level != CefrLevel.C1
                ? CefrLevel.values()[level.ordinal() + 1] : null);
        model.addAttribute("lessonsToday", progress.statistics(profile).lessonsToday());
        return "lessons";
    }
}
