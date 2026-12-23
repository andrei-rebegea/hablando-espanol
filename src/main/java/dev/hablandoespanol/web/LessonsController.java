package dev.hablandoespanol.web;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.LessonExplanations;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.StartingPoint;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.progress.LearningProgress;
import dev.hablandoespanol.review.Reviews;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The lessons page: what is due for review, the next lesson, every lesson grouped by level (finished ones can be repeated), and the
 * suggestion to raise the level when all lessons of the current level are finished. Combines progress (finished
 * lessons) and the curriculum (next lesson), so curriculum never depends on progress. Also the page of one lesson,
 * with its explanation, from which the learner starts the drill.
 */
@Controller
class LessonsController {

    private final CurrentProfile current;
    private final Curriculum curriculum;
    private final LessonExplanations explanations;
    private final LessonSentences sentences;
    private final LearningProgress progress;
    private final Reviews reviews;

    LessonsController(CurrentProfile current, Curriculum curriculum, LessonExplanations explanations,
                      LessonSentences sentences, LearningProgress progress, Reviews reviews) {
        this.current = current;
        this.curriculum = curriculum;
        this.explanations = explanations;
        this.sentences = sentences;
        this.progress = progress;
        this.reviews = reviews;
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
        model.addAttribute("sentences", sentences);
        model.addAttribute("finished", finished);
        model.addAttribute("suggestedLevel", completed && level != CefrLevel.C1
                ? CefrLevel.values()[level.ordinal() + 1] : null);
        model.addAttribute("lessonsToday", progress.statistics(profile).lessonsToday());
        model.addAttribute("review", reviews.overview(profile));
        return "lessons";
    }

    @GetMapping("/lessons/{lessonId}")
    String lesson(@PathVariable String lessonId, Model model) {
        Lesson lesson = curriculum.lesson(lessonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("lesson", lesson);
        model.addAttribute("theme", sentences.theme(lessonId));
        model.addAttribute("explanation", explanations.of(lessonId, current.require().castilian()));
        return "lesson";
    }
}
