package dev.hablandoespanol.questions.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.questions.GrammarQuestion;
import dev.hablandoespanol.questions.QuestionService;
import dev.hablandoespanol.questions.QuestionState;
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
 * The page for grammar questions. Forms are posted with htmx, which swaps the block in place; without JavaScript they
 * post normally and the page is shown again.
 */
@Controller
class QuestionController {

    private final CurrentProfile current;
    private final QuestionService questions;
    private final AnswerChecker checker;
    private final Curriculum curriculum;

    QuestionController(CurrentProfile current, QuestionService questions, AnswerChecker checker, Curriculum curriculum) {
        this.current = current;
        this.questions = questions;
        this.checker = checker;
        this.curriculum = curriculum;
    }

    @GetMapping("/questions")
    String page(@RequestParam(defaultValue = "false") boolean missing, Model model) {
        questions.prepare();
        return show(model, missing, "questions/page");
    }

    @PostMapping("/questions")
    String ask(@RequestParam(defaultValue = "") String text,
               @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        long profile = current.require().id();
        String view = htmx == null ? "questions/page" : "questions/page :: questions";
        int length = QuestionService.clean(text).length();
        if (length == 0 || length > QuestionService.MAX_LENGTH) {
            model.addAttribute("error", length == 0 ? "questions.error.empty" : "questions.error.tooLong");
            model.addAttribute("text", text);
            model.addAttribute("length", length);
            return show(model, false, view);
        }
        questions.ask(profile, text);
        return htmx == null ? "redirect:/questions" : show(model, false, view);
    }

    @PostMapping("/questions/{id}/retry")
    String retry(@PathVariable long id, @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        return one(questions.retry(current.require().id(), id).orElseThrow(QuestionController::notFound), htmx, model);
    }

    @PostMapping("/questions/{id}/report")
    String report(@PathVariable long id, @RequestParam boolean reported,
                  @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        return one(questions.report(current.require().id(), id, reported).orElseThrow(QuestionController::notFound),
                htmx, model);
    }

    @PostMapping("/questions/{id}/delete")
    String delete(@PathVariable long id, @RequestHeader(name = "HX-Request", required = false) String htmx) {
        if (!questions.delete(current.require().id(), id)) {
            throw notFound();
        }
        return htmx == null ? "redirect:/questions" : "questions/question :: deleted";
    }

    private String one(GrammarQuestion q, String htmx, Model model) {
        if (htmx == null) {
            return "redirect:/questions";
        }
        model.addAttribute("q", q);
        model.addAttribute("view", new View(current.require()));
        return "questions/question :: question";
    }

    private String show(Model model, boolean missing, String view) {
        Profile profile = current.require();
        List<GrammarQuestion> all = questions.of(profile.id());
        model.addAttribute("asked", all.size());
        model.addAttribute("missing", missing);
        model.addAttribute("list", missing
                ? all.stream().filter(q -> q.state() == QuestionState.NOT_IN_LESSONS).toList() : all);
        model.addAttribute("maxLength", QuestionService.MAX_LENGTH);
        model.addAttribute("view", new View(profile));
        return view;
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    /** Lets the templates add sources, forms and tables to an answer. */
    public final class View {
        private final Profile profile;

        private View(Profile profile) {
            this.profile = profile;
        }

        public AnswerDetails details(GrammarQuestion q) {
            return checker.details(q.answer(), q.calls(), profile.castilian());
        }

        public List<Lesson> lessons(GrammarQuestion q) {
            return q.lessonIds().stream().flatMap(id -> curriculum.lesson(id).stream()).collect(Collectors.toList());
        }
    }
}
