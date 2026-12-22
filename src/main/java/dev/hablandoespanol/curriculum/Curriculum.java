package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.profile.CefrLevel;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The fixed lesson sequence and the tense cue table. Immutable. Planning methods are pure functions of a level
 * and the set of lesson ids the learner has finished.
 */
public final class Curriculum {

    private final List<Lesson> lessons;
    private final Map<String, Lesson> byId;
    private final Map<Tense, List<String>> cues;

    public Curriculum(List<Lesson> lessons, Map<Tense, List<String>> cues) {
        if (lessons.isEmpty()) {
            throw new IllegalArgumentException("A curriculum needs at least one lesson");
        }
        this.lessons = List.copyOf(lessons);
        this.byId = lessons.stream().collect(Collectors.toUnmodifiableMap(Lesson::id, Function.identity()));
        var copy = new EnumMap<Tense, List<String>>(Tense.class);
        cues.forEach((t, c) -> copy.put(t, List.copyOf(c)));
        this.cues = Map.copyOf(copy);
    }

    /** All lessons in sequence order. */
    public List<Lesson> lessons() {
        return lessons;
    }

    public List<Lesson> lessons(CefrLevel level) {
        return lessons.stream().filter(l -> l.level() == level).toList();
    }

    public Optional<Lesson> lesson(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public boolean hasContent(CefrLevel level) {
        return lessons.stream().anyMatch(l -> l.level() == level);
    }

    /** Spanish time or context markers that introduce a sentence in this tense, for example {@code ayer}. */
    public List<String> cues(Tense tense) {
        return cues.getOrDefault(tense, List.of());
    }

    /**
     * The first lesson of the learner's level. Below the first level with content (A1 today), the first lesson
     * of that level; above the content (B2 today), nothing.
     */
    public StartingPoint startingPoint(CefrLevel level) {
        if (hasContent(level)) {
            return new StartingPoint(Optional.of(lessons(level).getFirst()), StartingPoint.Availability.AVAILABLE);
        }
        Lesson first = lessons.getFirst();
        return first.level().isAbove(level)
                ? new StartingPoint(Optional.of(first), StartingPoint.Availability.BELOW_AVAILABLE_CONTENT)
                : new StartingPoint(Optional.empty(), StartingPoint.Availability.NOT_AVAILABLE);
    }

    /** The first lesson, from the starting point onwards, that is not finished; empty when all are finished. */
    public Optional<Lesson> nextLesson(CefrLevel level, Set<String> finished) {
        return startingPoint(level).lesson().flatMap(start -> lessons.stream()
                .filter(l -> l.position() >= start.position())
                .filter(l -> !finished.contains(l.id()))
                .findFirst());
    }

    /** Whether the level has lessons and all of them are finished. */
    public boolean levelCompleted(CefrLevel level, Set<String> finished) {
        List<Lesson> ofLevel = lessons(level);
        return !ofLevel.isEmpty() && ofLevel.stream().allMatch(l -> finished.contains(l.id()));
    }
}
