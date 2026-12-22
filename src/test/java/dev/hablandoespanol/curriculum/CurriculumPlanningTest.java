package dev.hablandoespanol.curriculum;

import dev.hablandoespanol.profile.CefrLevel;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Starting point, next lesson and level completed, on the real lesson file. */
class CurriculumPlanningTest {

    private final Curriculum curriculum = CurriculumFileTest.CURRICULUM;

    private Lesson first(CefrLevel level) {
        return curriculum.lessons(level).getFirst();
    }

    @Test
    void a2Learner() {
        StartingPoint start = curriculum.startingPoint(CefrLevel.A2);
        assertThat(start.availability()).isEqualTo(StartingPoint.Availability.AVAILABLE);
        assertThat(start.lesson()).contains(first(CefrLevel.A2));
        assertThat(curriculum.nextLesson(CefrLevel.A2, Set.of())).contains(first(CefrLevel.A2));
    }

    @Test
    void b1Learner() {
        assertThat(curriculum.startingPoint(CefrLevel.B1).lesson()).contains(first(CefrLevel.B1));
        assertThat(curriculum.nextLesson(CefrLevel.B1, Set.of())).contains(first(CefrLevel.B1));
    }

    @Test
    void a1LearnerStartsWithA2() {
        StartingPoint start = curriculum.startingPoint(CefrLevel.A1);
        assertThat(start.availability()).isEqualTo(StartingPoint.Availability.BELOW_AVAILABLE_CONTENT);
        assertThat(start.lesson()).contains(first(CefrLevel.A2));
    }

    @Test
    void levelWithoutContent() {
        StartingPoint start = curriculum.startingPoint(CefrLevel.B2);
        assertThat(start.availability()).isEqualTo(StartingPoint.Availability.NOT_AVAILABLE);
        assertThat(start.lesson()).isEmpty();
        assertThat(curriculum.nextLesson(CefrLevel.B2, Set.of())).isEmpty();
    }

    @Test
    void nextLessonAfterTwoFinished() {
        var a2 = curriculum.lessons(CefrLevel.A2);
        assertThat(curriculum.nextLesson(CefrLevel.A2, Set.of(a2.get(0).id(), a2.get(1).id()))).contains(a2.get(2));
    }

    @Test
    void nextLessonSkipsFinishedOnesOutOfOrder() {
        var a2 = curriculum.lessons(CefrLevel.A2);
        assertThat(curriculum.nextLesson(CefrLevel.A2, Set.of(a2.get(1).id()))).contains(a2.get(0));
    }

    @Test
    void repeatingAPastLesson() {
        Lesson firstA2 = first(CefrLevel.A2);
        assertThat(curriculum.lesson(firstA2.id())).contains(firstA2);
    }

    @Test
    void allA2LessonsFinished() {
        Set<String> finished = new HashSet<>();
        curriculum.lessons(CefrLevel.A2).forEach(l -> finished.add(l.id()));
        assertThat(curriculum.levelCompleted(CefrLevel.A2, finished)).isTrue();
        assertThat(curriculum.nextLesson(CefrLevel.A2, finished)).contains(first(CefrLevel.B1));
        finished.remove(curriculum.lessons(CefrLevel.A2).getLast().id());
        assertThat(curriculum.levelCompleted(CefrLevel.A2, finished)).isFalse();
        assertThat(curriculum.levelCompleted(CefrLevel.B2, Set.of())).isFalse();
    }
}
