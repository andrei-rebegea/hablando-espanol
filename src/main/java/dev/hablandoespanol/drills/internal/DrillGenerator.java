package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.GrammarTarget;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.drills.Drill;
import dev.hablandoespanol.drills.DrillItem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Builds drill items from a lesson: every combination of verb, tense and person of the lesson is a candidate;
 * candidates are drawn in shuffled rounds, so an item is not repeated before the others were used and never
 * twice in a row. Without the Castilian option there are no {@code vosotros} candidates; with it, at least one
 * {@code vosotros} item is guaranteed when the lesson has that person.
 */
public final class DrillGenerator {

    private record Candidate(String verb, Tense tense, Person person) {
    }

    private final Curriculum curriculum;

    public DrillGenerator(Curriculum curriculum) {
        this.curriculum = curriculum;
    }

    public Drill generate(Lesson lesson, boolean castilian, RandomGenerator random) {
        return generate(lesson, castilian, random, Drill.DEFAULT_SIZE);
    }

    public Drill generate(Lesson lesson, boolean castilian, RandomGenerator random, int size) {
        List<Candidate> candidates = new ArrayList<>();
        for (GrammarTarget target : lesson.grammar()) {
            for (Person person : target.persons()) {
                if (person == Person.VOSOTROS && !castilian) {
                    continue;
                }
                for (String verb : lesson.verbs()) {
                    candidates.add(new Candidate(verb, target.tense(), person));
                }
            }
        }
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("Lesson " + lesson.id() + " has no items for this learner");
        }

        List<Candidate> picked = new ArrayList<>(size);
        while (picked.size() < size) {
            List<Candidate> round = new ArrayList<>(candidates);
            shuffle(round, random);
            if (!picked.isEmpty() && round.size() > 1 && round.getFirst().equals(picked.getLast())) {
                round.add(round.removeFirst());
            }
            for (Candidate c : round) {
                if (picked.size() == size) {
                    break;
                }
                picked.add(c);
            }
        }

        if (castilian && picked.stream().noneMatch(c -> c.person() == Person.VOSOTROS)) {
            List<Candidate> vosotros = candidates.stream().filter(c -> c.person() == Person.VOSOTROS).toList();
            if (!vosotros.isEmpty()) {
                picked.set(random.nextInt(size), vosotros.get(random.nextInt(vosotros.size())));
            }
        }

        List<DrillItem> items = new ArrayList<>(size);
        for (int i = 0; i < picked.size(); i++) {
            Candidate c = picked.get(i);
            List<String> cues = curriculum.cues(c.tense());
            items.add(new DrillItem(i + 1, c.verb(), c.tense(), c.person(), cues.get(random.nextInt(cues.size()))));
        }
        return new Drill(lesson.id(), items);
    }

    private static <T> void shuffle(List<T> list, RandomGenerator random) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            T t = list.get(i);
            list.set(i, list.get(j));
            list.set(j, t);
        }
    }
}
