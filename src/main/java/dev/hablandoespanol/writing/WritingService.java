package dev.hablandoespanol.writing;

import dev.hablandoespanol.writing.internal.CorrectionChecker;
import dev.hablandoespanol.writing.internal.CorrectionUnavailableException;
import dev.hablandoespanol.writing.internal.Instructions;
import dev.hablandoespanol.writing.internal.ModelAnswer;
import dev.hablandoespanol.writing.internal.SentenceCorrector;
import dev.hablandoespanol.writing.internal.TextDiff;
import dev.hablandoespanol.writing.internal.WritingSentenceRepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Saves the sentences of learners and has them corrected. No method runs in one transaction, because the database
 * must not wait for the model: a sentence is first saved as waiting and then saved again with its correction.
 */
@Service
@EnableConfigurationProperties(WritingSettings.class)
public class WritingService {

    public static final int MAX_LENGTH = 200;
    /** How many sentences the task asks for. */
    public static final int SENTENCES = 3;

    private final WritingSentenceRepository sentences;
    private final SentenceCorrector corrector;
    private final CorrectionChecker checker;
    private final WritingSettings settings;
    private final Clock clock;

    WritingService(WritingSentenceRepository sentences, SentenceCorrector corrector, CorrectionChecker checker,
                   WritingSettings settings, Clock clock) {
        this.sentences = sentences;
        this.corrector = corrector;
        this.checker = checker;
        this.settings = settings;
        this.clock = clock;
    }

    /** One line without extra spaces, which is how a sentence is counted, saved and corrected. */
    public static String clean(String text) {
        return text == null ? "" : text.strip().replaceAll("\\s+", " ");
    }

    /** Loads the model in the background. */
    public void prepare() {
        corrector.prepare();
    }

    /**
     * Saves a sentence and corrects it. Without a model the sentence stays {@link SentenceState#WAITING}.
     *
     * @throws IllegalArgumentException when the text is empty or longer than {@link #MAX_LENGTH}
     */
    public WritingSentence submit(long profileId, String lessonId, String text) {
        String original = clean(text);
        if (original.isEmpty() || original.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("A sentence has 1 to " + MAX_LENGTH + " characters");
        }
        return correct(sentences.save(WritingSentence.waiting(profileId, lessonId, original,
                clock.instant().truncatedTo(ChronoUnit.MICROS))));
    }

    /** Asks again for the correction of a waiting sentence; other sentences stay as they are. */
    public Optional<WritingSentence> retry(long profileId, long sentenceId) {
        return sentences.findByIdAndProfileId(sentenceId, profileId).map(s -> s.isWaiting() ? correct(s) : s);
    }

    /** Marks the correction as wrong in the eyes of the learner, or withdraws that. */
    public Optional<WritingSentence> report(long profileId, long sentenceId, boolean reported) {
        return sentences.findByIdAndProfileId(sentenceId, profileId)
                .map(s -> s.isWaiting() ? s : sentences.save(s.withReported(reported)));
    }

    private WritingSentence correct(WritingSentence s) {
        ModelAnswer answer;
        try {
            answer = corrector.correct(s.original());
        } catch (CorrectionUnavailableException e) {
            return s;
        }
        boolean unchanged = TextDiff.sameSentence(s.original(), answer.corrected());
        String corrected = clean(unchanged ? s.original() : answer.corrected());
        return sentences.save(new WritingSentence(s.id(), s.profileId(), s.lessonId(), s.original(), corrected,
                answer.explanation(), unchanged ? SentenceState.NO_MISTAKE_FOUND : SentenceState.CORRECTED,
                checker.hint(corrected).orElse(null), false, settings.model(), Instructions.CURRENT.version(),
                answer.raw(), answer.seconds(), s.writtenAt(),
                unchanged ? List.of() : checker.mistakes(s.original(), answer)));
    }

    /** What the learner wrote today for a lesson, oldest first. */
    public List<WritingSentence> today(long profileId, String lessonId) {
        return sentences.findByProfileIdAndLessonIdAndWrittenAtGreaterThanEqualOrderByWrittenAtAscIdAsc(profileId,
                lessonId, LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant());
    }

    /**
     * The learner's mistakes per category, most frequent first, and the sentences, newest first.
     *
     * @param category only the sentences with this kind of mistake, or {@code null} for all
     */
    public WritingOverview overview(long profileId, MistakeCategory category) {
        List<WritingSentence> all = sentences.findByProfileIdOrderByWrittenAtDescIdDesc(profileId);
        Map<MistakeCategory, Integer> counts = new EnumMap<>(MistakeCategory.class);
        all.stream().filter(WritingSentence::isCounted).flatMap(s -> s.mistakes().stream())
                .forEach(m -> counts.merge(m.category(), 1, Integer::sum));
        Map<MistakeCategory, Integer> sorted = new LinkedHashMap<>();
        counts.entrySet().stream().sorted(Map.Entry.<MistakeCategory, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey())).forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return new WritingOverview(sorted, all.stream().filter(s -> category == null
                || s.mistakes().stream().anyMatch(m -> m.category() == category)).toList(), all.size());
    }
}
