package dev.hablandoespanol.conjugation.reference;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The comparison logic itself, on small fixtures (spec scenarios "Full reference check" and
 * "Stale discrepancy").
 */
class ReferenceComparisonTest {

    private static final Map<String, Map<String, String>> REFERENCE = Map.of(
            "reír", Map.of("PRETERITE|EL|STANDARD", "rió", "PRETERITE|YO|STANDARD", "reí"));

    private static final Map<String, String> ENGINE = Map.of(
            "PRETERITE|EL|STANDARD", "rio", "PRETERITE|YO|STANDARD", "reí");

    private static final KnownDiscrepancy RIO = new KnownDiscrepancy(
            FormKey.parse("reír|PRETERITE|EL|STANDARD"), "rió", "rio", "pre-2010 orthography");

    @Test
    void everyFormMatchesOrIsListed() {
        var result = ReferenceComparison.compare(REFERENCE, verb -> ENGINE, List.of(RIO));
        assertThat(result.passed()).isTrue();
        assertThat(result.compared()).isEqualTo(2);
    }

    @Test
    void unlistedDifferenceFails() {
        var result = ReferenceComparison.compare(REFERENCE, verb -> ENGINE, List.of());
        assertThat(result.passed()).isFalse();
        assertThat(result.mismatches()).extracting(m -> m.key().toString())
                .containsExactly("reír|PRETERITE|EL|STANDARD");
    }

    @Test
    void listedEntryThatNowMatchesIsStale() {
        var nowMatching = Map.of("PRETERITE|EL|STANDARD", "rió", "PRETERITE|YO|STANDARD", "reí");
        var result = ReferenceComparison.compare(REFERENCE, verb -> nowMatching, List.of(RIO));
        assertThat(result.passed()).isFalse();
        assertThat(result.mismatches()).isEmpty();
        assertThat(result.stale()).singleElement()
                .satisfies(s -> assertThat(s.why()).isEqualTo("the engine now matches the reference"));
    }

    @Test
    void listedEntryWithADifferentEngineFormFails() {
        var changed = Map.of("PRETERITE|EL|STANDARD", "riyó", "PRETERITE|YO|STANDARD", "reí");
        var result = ReferenceComparison.compare(REFERENCE, verb -> changed, List.of(RIO));
        assertThat(result.mismatches()).hasSize(1);
        assertThat(result.stale()).hasSize(1);
    }

    @Test
    void listedEntryForAFormNotInTheReferenceIsStale() {
        var unknown = new KnownDiscrepancy(FormKey.parse("oír|PRETERITE|EL|STANDARD"), "oyó", "oió", "test");
        var result = ReferenceComparison.compare(REFERENCE, verb -> ENGINE, List.of(RIO, unknown));
        assertThat(result.stale()).singleElement()
                .satisfies(s -> assertThat(s.why()).isEqualTo("the form is not in the reference"));
    }

    @Test
    void reasonIsRequired() {
        assertThatThrownBy(() -> new KnownDiscrepancy(FormKey.parse("a|b"), "x", "y", " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
