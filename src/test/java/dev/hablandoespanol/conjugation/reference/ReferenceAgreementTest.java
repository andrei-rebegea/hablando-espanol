package dev.hablandoespanol.conjugation.reference;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Spec requirement "Agreement with the reference dataset": the engine against the full Jehle database.
 * <p>
 * The reference data is third-party material and is not committed. Run {@code scripts/fetch-reference-data.sh}
 * to download it locally; without it this test is skipped.
 */
class ReferenceAgreementTest {

    private static final ConjugationEngine ENGINE = new ConjugationEngine();

    @Test
    void engineAgreesWithTheReference() {
        assumeTrue(Files.isDirectory(JehleReference.DEFAULT_DIRECTORY),
                "Reference data not found: run scripts/fetch-reference-data.sh to download it");
        Map<String, Map<String, String>> reference = JehleReference.load(JehleReference.DEFAULT_DIRECTORY);
        List<KnownDiscrepancy> known = KnownDiscrepancy.load(KnownDiscrepancy.DEFAULT_FILE);

        var result = ReferenceComparison.compare(reference,
                verb -> EngineForms.of(ENGINE.paradigm(verb)), known);

        assertThat(reference).hasSizeGreaterThan(600);
        assertThat(result.compared()).isGreaterThan(30_000);
        assertThat(result.mismatches())
                .as("forms that differ from the reference and are not in known-discrepancies.yaml (%d):%n%s",
                        result.mismatches().size(), report(result.mismatches()))
                .isEmpty();
        assertThat(result.stale())
                .as("stale entries in known-discrepancies.yaml:%n%s", report(result.stale()))
                .isEmpty();
    }

    private static String report(List<?> items) {
        return items.stream().limit(200).map(Object::toString).collect(Collectors.joining("\n"));
    }
}
