package dev.hablandoespanol.dele;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PassRuleTest {

    private final DeleExam b2 = DeleStructure.loadDefault().exam(DeleLevel.B2);

    @Test
    void pass() {
        ExamResult r = b2.result(Map.of("P1", 18, "P3", 15, "P2", 16, "P4", 17));
        assertThat(r.total()).isEqualTo(66);
        assertThat(r.verdict()).isEqualTo(Verdict.APTO);
    }

    @Test
    void noCompensationBetweenGroups() {
        ExamResult r = b2.result(Map.of("P1", 25, "P3", 24, "P2", 14, "P4", 14));
        assertThat(r.total()).isEqualTo(77);
        assertThat(r.groupScores()).containsEntry(1, 49).containsEntry(2, 28);
        assertThat(r.verdict()).isEqualTo(Verdict.NO_APTO);
    }

    @Test
    void bothGroupsAtTheMinimumPass() {
        assertThat(b2.result(Map.of("P1", 15, "P3", 15, "P2", 15, "P4", 15)).verdict()).isEqualTo(Verdict.APTO);
    }

    @Test
    void totalBelowSixtyFails() {
        assertThat(b2.result(Map.of("P1", 15, "P3", 14, "P2", 15, "P4", 15)).verdict()).isEqualTo(Verdict.NO_APTO);
    }

    @Test
    void rejectsMissingOrInvalidScores() {
        assertThatThrownBy(() -> b2.result(Map.of("P1", 15, "P2", 15, "P3", 15)))
                .hasMessageContaining("Missing score");
        assertThatThrownBy(() -> b2.result(Map.of("P1", 26, "P2", 15, "P3", 15, "P4", 15)))
                .hasMessageContaining("outside");
        assertThatThrownBy(() -> b2.result(Map.of("P1", 1, "P2", 1, "P3", 1, "P4", 1, "P5", 1)))
                .hasMessageContaining("no test P5");
    }
}
