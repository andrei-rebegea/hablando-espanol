package dev.hablandoespanol.curriculum;

import java.util.List;
import java.util.Map;

/** The theme of every lesson and its drill sentences. Immutable. */
public final class LessonSentences {

    /**
     * @param theme     the Romanian name of the theme
     * @param sentences the sentences, most of them about the theme
     */
    public record Themed(String theme, List<Sentence> sentences) {
        public Themed {
            sentences = List.copyOf(sentences);
        }
    }

    private final Map<String, Themed> byLesson;

    public LessonSentences(Map<String, Themed> byLesson) {
        this.byLesson = Map.copyOf(byLesson);
    }

    /** The theme of a lesson. */
    public String theme(String lessonId) {
        return get(lessonId).theme();
    }

    public List<Sentence> of(String lessonId) {
        return get(lessonId).sentences();
    }

    private Themed get(String lessonId) {
        Themed themed = byLesson.get(lessonId);
        if (themed == null) {
            throw new IllegalArgumentException("No sentences for lesson " + lessonId);
        }
        return themed;
    }
}
