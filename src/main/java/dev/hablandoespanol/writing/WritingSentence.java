package dev.hablandoespanol.writing;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.List;

/**
 * A sentence written by a learner and its correction.
 *
 * @param corrected    the corrected sentence, {@code null} while {@link SentenceState#WAITING}
 * @param hint         verb forms that do not exist, found without the model: "dormieron → durmieron"; or {@code null}
 * @param reported     whether the learner thinks that the correction is wrong
 * @param instructions the version of the instructions given to the model
 * @param rawAnswer    the answer of the model as it came, so that old sentences can be checked again
 */
@Table("writing_sentence")
public record WritingSentence(@Id Long id, long profileId, String lessonId, String original, String corrected,
                              String explanation, SentenceState state, String hint, boolean reported, String model,
                              String instructions, String rawAnswer, Double seconds, Instant writtenAt,
                              @MappedCollection(idColumn = "sentence_id", keyColumn = "position")
                              List<WritingMistake> mistakes) {
    public WritingSentence {
        mistakes = mistakes == null ? List.of() : List.copyOf(mistakes);
    }

    static WritingSentence waiting(long profileId, String lessonId, String original, Instant writtenAt) {
        return new WritingSentence(null, profileId, lessonId, original, null, null, SentenceState.WAITING, null, false,
                null, null, null, null, writtenAt, List.of());
    }

    public WritingSentence withId(Long id) {
        return new WritingSentence(id, profileId, lessonId, original, corrected, explanation, state, hint, reported,
                model, instructions, rawAnswer, seconds, writtenAt, mistakes);
    }

    WritingSentence withReported(boolean reported) {
        return new WritingSentence(id, profileId, lessonId, original, corrected, explanation, state, hint, reported,
                model, instructions, rawAnswer, seconds, writtenAt, mistakes);
    }

    /** Whether the engine disagrees with a part of the correction. */
    public boolean isUncertain() {
        return mistakes.stream().anyMatch(m -> m.formCheck() == FormCheck.UNCERTAIN);
    }

    public boolean isWaiting() {
        return state == SentenceState.WAITING;
    }

    /** Whether the mistakes are counted: not when the correction is reported or uncertain. */
    public boolean isCounted() {
        return !reported && !isUncertain();
    }
}
