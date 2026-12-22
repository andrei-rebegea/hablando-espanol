package dev.hablandoespanol.dele;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * One of the four tests (pruebas) of a DELE exam.
 *
 * @param id                 {@code P1} .. {@code P4}
 * @param name               the official Spanish name of the test
 * @param skills             the skills the test assesses (integrated tests assess more than one)
 * @param primarySkill       the skill a lesson practises to prepare for this test
 * @param minutes            the duration of the test
 * @param preparationMinutes preparation time before the test, 0 if none
 * @param points             the maximum score
 * @param group              the grading group, 1 or 2
 * @param tasks              the tasks in order
 * @param provenance         the source of this entry
 */
public record DeleTest(String id, String name, Set<Skill> skills, Skill primarySkill, int minutes,
                       int preparationMinutes, int points, int group, List<DeleTask> tasks, Provenance provenance) {
    public DeleTest {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        skills = Set.copyOf(skills);
        Objects.requireNonNull(primarySkill);
        tasks = List.copyOf(tasks);
        Objects.requireNonNull(provenance);
    }
}
