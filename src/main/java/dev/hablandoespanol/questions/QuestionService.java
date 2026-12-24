package dev.hablandoespanol.questions;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.questions.internal.AnswerInstructions;
import dev.hablandoespanol.questions.internal.AnswerUnavailableException;
import dev.hablandoespanol.questions.internal.GrammarQuestionRepository;
import dev.hablandoespanol.questions.internal.ModelReply;
import dev.hablandoespanol.questions.internal.QuestionAnswerer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Saves the questions of learners and has them answered. No method runs in one transaction, because the database must
 * not wait for the model: a question is first saved as waiting and then saved again with its answer.
 */
@Service
@EnableConfigurationProperties(QuestionSettings.class)
public class QuestionService {

    public static final int MAX_LENGTH = 300;

    private final GrammarQuestionRepository questions;
    private final QuestionAnswerer answerer;
    private final Curriculum curriculum;
    private final QuestionSettings settings;
    private final Clock clock;

    QuestionService(GrammarQuestionRepository questions, QuestionAnswerer answerer, Curriculum curriculum,
                    QuestionSettings settings, Clock clock) {
        this.questions = questions;
        this.answerer = answerer;
        this.curriculum = curriculum;
        this.settings = settings;
        this.clock = clock;
    }

    /** One line without extra spaces, which is how a question is counted, saved and asked. */
    public static String clean(String text) {
        return text == null ? "" : text.strip().replaceAll("\\s+", " ");
    }

    /** Loads the model in the background. */
    public void prepare() {
        answerer.prepare();
    }

    /**
     * Saves a question and answers it. Without a model the question stays {@link QuestionState#WAITING}.
     *
     * @throws IllegalArgumentException when the text is empty or longer than {@link #MAX_LENGTH}
     */
    public GrammarQuestion ask(long profileId, String text) {
        String question = clean(text);
        if (question.isEmpty() || question.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("A question has 1 to " + MAX_LENGTH + " characters");
        }
        return answer(questions.save(GrammarQuestion.waiting(profileId, question,
                clock.instant().truncatedTo(ChronoUnit.MICROS))));
    }

    /** Asks a waiting question again; answered ones stay as they are. */
    public Optional<GrammarQuestion> retry(long profileId, long id) {
        return questions.findByIdAndProfileId(id, profileId).map(q -> q.isWaiting() ? answer(q) : q);
    }

    /** Marks the answer as wrong in the eyes of the learner, or withdraws that. */
    public Optional<GrammarQuestion> report(long profileId, long id, boolean reported) {
        return questions.findByIdAndProfileId(id, profileId)
                .map(q -> q.isWaiting() ? q : questions.save(q.withReported(reported)));
    }

    /** @return whether the question existed and belonged to the learner */
    public boolean delete(long profileId, long id) {
        var found = questions.findByIdAndProfileId(id, profileId);
        found.ifPresent(questions::delete);
        return found.isPresent();
    }

    /** The learner's questions, newest first. */
    public List<GrammarQuestion> of(long profileId) {
        return questions.findByProfileIdOrderByAskedAtDescIdDesc(profileId);
    }

    private GrammarQuestion answer(GrammarQuestion q) {
        long start = System.nanoTime();
        ModelReply reply;
        try {
            reply = answerer.answer(q.question());
        } catch (AnswerUnavailableException e) {
            return q;
        }
        QuestionState state = switch (reply.coverage()) {
            case "answered" -> QuestionState.ANSWERED;
            case "not_in_lessons" -> QuestionState.NOT_IN_LESSONS;
            default -> QuestionState.PARTLY;
        };
        // A model can name a lesson that does not exist.
        String lessons = state == QuestionState.NOT_IN_LESSONS ? "" : String.join(",", reply.lessons().stream()
                .map(String::strip).distinct().filter(id -> curriculum.lesson(id).isPresent()).toList());
        String calls = String.join(",", reply.calls().stream().map(c -> c.replace(',', ' ')).distinct().toList());
        return questions.save(new GrammarQuestion(q.id(), q.profileId(), q.question(), state, reply.answer().strip(),
                lessons, calls, false, settings.model(), AnswerInstructions.CURRENT.version(), reply.raw(),
                Math.round((System.nanoTime() - start) / 1e7) / 100.0, q.askedAt()));
    }
}
