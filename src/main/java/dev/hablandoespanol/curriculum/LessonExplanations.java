package dev.hablandoespanol.curriculum;

import java.util.Map;

/** The explanation of every lesson, with and without {@code vosotros}. Immutable. */
public final class LessonExplanations {

    /** Both versions of one lesson's explanation. */
    public record Versions(LessonExplanation castilian, LessonExplanation withoutVosotros) {
    }

    private final Map<String, Versions> byLesson;

    public LessonExplanations(Map<String, Versions> byLesson) {
        this.byLesson = Map.copyOf(byLesson);
    }

    /**
     * @param castilian whether to include {@code vosotros}
     * @throws IllegalArgumentException if the lesson is unknown
     */
    public LessonExplanation of(String lessonId, boolean castilian) {
        Versions versions = byLesson.get(lessonId);
        if (versions == null) {
            throw new IllegalArgumentException("No explanation for lesson " + lessonId);
        }
        return castilian ? versions.castilian() : versions.withoutVosotros();
    }
}
