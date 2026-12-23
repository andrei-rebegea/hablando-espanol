package dev.hablandoespanol.writing.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.writing.MistakeCategory;
import dev.hablandoespanol.writing.WritingSentence;
import dev.hablandoespanol.writing.WritingService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The writing task of a lesson and the overview of mistakes. Forms are posted with htmx, which swaps the block in
 * place; without JavaScript they post normally and the page is shown again.
 */
@Controller
class WritingController {

    private static final int VERBS_SHOWN = 6;

    private final CurrentProfile current;
    private final Curriculum curriculum;
    private final LessonSentences themes;
    private final WritingService writing;

    WritingController(CurrentProfile current, Curriculum curriculum, LessonSentences themes, WritingService writing) {
        this.current = current;
        this.curriculum = curriculum;
        this.themes = themes;
        this.writing = writing;
    }

    @GetMapping("/lessons/{lessonId}/writing")
    String task(@PathVariable String lessonId, Model model) {
        long profile = current.require().id();
        Lesson lesson = lesson(lessonId);
        writing.prepare();
        return show(model, lesson, profile, "writing/task");
    }

    @PostMapping("/lessons/{lessonId}/writing")
    String submit(@PathVariable String lessonId, @RequestParam(defaultValue = "") String text,
                  @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        long profile = current.require().id();
        Lesson lesson = lesson(lessonId);
        int length = WritingService.clean(text).length();
        if (length == 0 || length > WritingService.MAX_LENGTH) {
            model.addAttribute("error", length == 0 ? "writing.error.empty" : "writing.error.tooLong");
            model.addAttribute("text", text);
            model.addAttribute("length", length);
            return show(model, lesson, profile, htmx == null ? "writing/task" : "writing/task :: writing");
        }
        writing.submit(profile, lessonId, text);
        return htmx == null ? "redirect:/lessons/" + lessonId + "/writing"
                : show(model, lesson, profile, "writing/task :: writing");
    }

    @PostMapping("/writing/{id}/retry")
    String retry(@PathVariable long id, @RequestHeader(name = "HX-Request", required = false) String htmx,
                 Model model) {
        return one(writing.retry(current.require().id(), id).orElseThrow(WritingController::notFound), htmx, model);
    }

    @PostMapping("/writing/{id}/report")
    String report(@PathVariable long id, @RequestParam boolean reported,
                  @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        return one(writing.report(current.require().id(), id, reported).orElseThrow(WritingController::notFound),
                htmx, model);
    }

    @GetMapping("/writing/mistakes")
    String mistakes(@RequestParam(required = false) MistakeCategory category, Model model) {
        model.addAttribute("overview", writing.overview(current.require().id(), category));
        model.addAttribute("category", category);
        model.addAttribute("titles", curriculum.lessons().stream().collect(Collectors.toMap(Lesson::id, Lesson::title)));
        model.addAttribute("diffs", new Diffs());
        return "writing/mistakes";
    }

    private static String one(WritingSentence sentence, String htmx, Model model) {
        if (htmx == null) {
            return "redirect:/lessons/" + sentence.lessonId() + "/writing";
        }
        model.addAttribute("s", sentence);
        model.addAttribute("diffs", new Diffs());
        return "writing/sentence :: sentence";
    }

    private String show(Model model, Lesson lesson, long profile, String view) {
        model.addAttribute("lesson", lesson);
        model.addAttribute("theme", themes.theme(lesson.id()));
        model.addAttribute("verbs", String.join(", ",
                lesson.verbs().subList(0, Math.min(VERBS_SHOWN, lesson.verbs().size()))));
        model.addAttribute("tenses", lesson.tenses().stream().map(t -> t.spanishName()).distinct()
                .collect(Collectors.joining(", ")));
        List<WritingSentence> written = writing.today(profile, lesson.id());
        model.addAttribute("sentences", written);
        model.addAttribute("wanted", WritingService.SENTENCES);
        model.addAttribute("maxLength", WritingService.MAX_LENGTH);
        model.addAttribute("diffs", new Diffs());
        return view;
    }

    private Lesson lesson(String id) {
        return curriculum.lesson(id).orElseThrow(WritingController::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    /** Lets the templates mark the changed parts of a sentence. */
    public static final class Diffs {
        public TextDiff of(WritingSentence s) {
            return new TextDiff(s.original(), s.corrected());
        }
    }
}
