package dev.hablandoespanol.dele;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Scenarios of the dele-exam-structure spec, against the real data file. */
class DeleStructureFileTest {

    private final DeleStructure structure = DeleStructure.loadDefault();

    @Test
    void describesB1B2AndC1() {
        assertThat(structure.exams()).extracting(DeleExam::level)
                .containsExactly(DeleLevel.B1, DeleLevel.B2, DeleLevel.C1);
        for (DeleExam exam : structure.exams()) {
            assertThat(exam.tests()).hasSize(4).allSatisfy(t -> assertThat(t.points()).isEqualTo(25));
        }
    }

    @Test
    void deleB2Tests() {
        List<DeleTest> tests = structure.exam(DeleLevel.B2).tests();
        assertThat(tests).extracting(DeleTest::id).containsExactly("P1", "P2", "P3", "P4");
        assertThat(tests).extracting(DeleTest::primarySkill)
                .containsExactly(Skill.READING, Skill.LISTENING, Skill.WRITING, Skill.SPEAKING);
        assertThat(tests).extracting(DeleTest::minutes).containsExactly(70, 40, 80, 20);
        assertThat(tests).extracting(DeleTest::preparationMinutes).containsExactly(0, 0, 0, 20);
        assertThat(tests).extracting(DeleTest::points).containsOnly(25);
    }

    @Test
    void tasksOfTheB2ReadingTest() {
        DeleTest reading = structure.exam(DeleLevel.B2).test("P1").orElseThrow();
        assertThat(reading.tasks()).hasSize(4);
        DeleTask fourth = reading.tasks().get(3);
        assertThat(fourth.type()).isEqualTo("gap-fill-3-options");
        assertThat(fourth.items()).isEqualTo(14);
    }

    @Test
    void lookingUpATask() {
        TaskReference ref = structure.task("B2.P1.T4");
        assertThat(ref.exam().level()).isEqualTo(DeleLevel.B2);
        assertThat(ref.test().id()).isEqualTo("P1");
        assertThat(ref.task().type()).isEqualTo("gap-fill-3-options");
    }

    @Test
    void unknownTask() {
        assertThat(structure.findTask("B2.P9.T1")).isEmpty();
        assertThatThrownBy(() -> structure.task("B2.P9.T1"))
                .isInstanceOf(UnknownDeleTaskException.class)
                .hasMessageContaining("B2.P9.T1");
    }

    @Test
    void b2Groups() {
        DeleExam b2 = structure.exam(DeleLevel.B2);
        assertThat(b2.group(1)).extracting(DeleTest::primarySkill).containsExactly(Skill.READING, Skill.WRITING);
        assertThat(b2.group(2)).extracting(DeleTest::primarySkill)
                .containsExactly(Skill.LISTENING, Skill.SPEAKING);
    }

    @Test
    void b1GroupsFollowTheSameRule() {
        DeleExam b1 = structure.exam(DeleLevel.B1);
        assertThat(b1.group(1)).extracting(DeleTest::id).containsExactly("P1", "P3");
        assertThat(b1.group(2)).extracting(DeleTest::id).containsExactly("P2", "P4");
    }

    @Test
    void listingUnverifiedEntries() {
        List<UnverifiedEntry> unverified = structure.unverified();
        assertThat(unverified).isNotEmpty()
                .allSatisfy(e -> assertThat(e.source().source()).isNotBlank())
                .extracting(UnverifiedEntry::path)
                .contains("B1", "B1.P1", "C1", "B2.P1.T1")
                .doesNotContain("B2", "B2.P1", "B2.P1.T4");
        // Every entry that is not listed is verified.
        long entries = structure.exams().stream()
                .mapToLong(e -> 1 + e.tests().size() + e.tests().stream().mapToLong(t -> t.tasks().size()).sum())
                .sum();
        long verified = structure.exams().stream().mapToLong(e -> (e.provenance().verified() ? 1 : 0)
                + e.tests().stream().mapToLong(t -> (t.provenance().verified() ? 1 : 0)
                + t.tasks().stream().filter(k -> k.provenance().verified()).count()).sum()).sum();
        assertThat(unverified).hasSize((int) (entries - verified));
    }

    @Test
    void taskDescriptionsAreFilledIn() {
        structure.exams().forEach(e -> e.tests().forEach(t -> t.tasks().forEach(k ->
                assertThat(k.description()).as(k.id()).hasSizeGreaterThan(20))));
    }

    @Test
    void integratedC1TestsHaveAPrimarySkill() {
        DeleTest p3 = structure.exam(DeleLevel.C1).test("P3").orElseThrow();
        assertThat(p3.skills()).isEqualTo(Set.of(Skill.LISTENING, Skill.WRITING));
        assertThat(p3.primarySkill()).isEqualTo(Skill.WRITING);
        assertThat(p3.group()).isEqualTo(1);
    }

    /** Not an assertion: prints what still has to be checked against the official documents. */
    @Test
    void printsUnverifiedEntries() {
        structure.unverified().forEach(e -> System.out.println("unverified " + e.path() + " <- " + e.source().source()));
    }
}
