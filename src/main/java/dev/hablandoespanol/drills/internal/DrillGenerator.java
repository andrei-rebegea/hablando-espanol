package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.curriculum.LessonSentences;
import dev.hablandoespanol.curriculum.Sentence;
import dev.hablandoespanol.drills.Drill;
import dev.hablandoespanol.drills.DrillItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Builds a drill from different sentences of a lesson, in random order. Without the Castilian option there are no
 * {@code vosotros} sentences; with it, at least one is guaranteed when the lesson has any.
 */
public final class DrillGenerator {

    private final LessonSentences sentences;

    public DrillGenerator(LessonSentences sentences) {
        this.sentences = sentences;
    }

    public Drill generate(String lessonId, boolean castilian, RandomGenerator random) {
        return generate(lessonId, castilian, random, Drill.DEFAULT_SIZE);
    }

    public Drill generate(String lessonId, boolean castilian, RandomGenerator random, int size) {
        List<Sentence> shuffled = new ArrayList<>(sentences.of(lessonId));
        shuffled.removeIf(s -> !castilian && s.person() == Person.VOSOTROS);
        if (shuffled.size() < size) {
            throw new IllegalArgumentException("Lesson " + lessonId + " has fewer than " + size + " sentences");
        }
        Collections.shuffle(shuffled, random);

        List<Sentence> picked = new ArrayList<>(shuffled.subList(0, size));
        if (picked.stream().noneMatch(s -> s.person() == Person.VOSOTROS)) {
            shuffled.stream().filter(s -> s.person() == Person.VOSOTROS).findFirst()
                    .ifPresent(s -> picked.set(random.nextInt(size), s));
        }

        List<DrillItem> items = new ArrayList<>(size);
        for (Sentence s : picked) {
            items.add(DrillItem.of(items.size() + 1, lessonId, s));
        }
        return new Drill(lessonId, items);
    }
}
