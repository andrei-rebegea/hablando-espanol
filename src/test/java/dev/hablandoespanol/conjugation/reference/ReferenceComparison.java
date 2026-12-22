package dev.hablandoespanol.conjugation.reference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Compares engine forms with reference forms, taking known discrepancies into account.
 */
public final class ReferenceComparison {

    /** A difference that is not (or no longer exactly) in the known-discrepancies list. */
    public record Mismatch(FormKey key, String reference, String engine) {
        @Override
        public String toString() {
            return key + ": reference '" + reference + "', engine '" + engine + "'";
        }
    }

    /** A known discrepancy that no longer applies. */
    public record Stale(KnownDiscrepancy discrepancy, String why) {
        @Override
        public String toString() {
            return discrepancy.key() + ": " + why;
        }
    }

    public record Result(int compared, List<Mismatch> mismatches, List<Stale> stale) {
        public boolean passed() {
            return mismatches.isEmpty() && stale.isEmpty();
        }
    }

    private ReferenceComparison() {
    }

    /**
     * @param reference forms by verb and slot
     * @param engine    the engine's forms for a verb, by slot
     * @param known     accepted discrepancies
     */
    public static Result compare(Map<String, Map<String, String>> reference,
                                 Function<String, Map<String, String>> engine,
                                 List<KnownDiscrepancy> known) {
        Map<FormKey, KnownDiscrepancy> byKey = new HashMap<>();
        for (KnownDiscrepancy d : known) {
            if (byKey.put(d.key(), d) != null) {
                throw new IllegalArgumentException("Duplicate known discrepancy " + d.key());
            }
        }
        List<Mismatch> mismatches = new ArrayList<>();
        List<Stale> stale = new ArrayList<>();
        Set<FormKey> seen = new HashSet<>();
        int compared = 0;

        for (var verb : reference.entrySet()) {
            Map<String, String> actual = engine.apply(verb.getKey());
            for (var slot : verb.getValue().entrySet()) {
                FormKey key = new FormKey(verb.getKey(), slot.getKey());
                String expected = slot.getValue();
                String produced = actual.getOrDefault(slot.getKey(), "<none>");
                KnownDiscrepancy discrepancy = byKey.get(key);
                seen.add(key);
                compared++;
                if (expected.equals(produced)) {
                    if (discrepancy != null) {
                        stale.add(new Stale(discrepancy, "the engine now matches the reference"));
                    }
                } else if (discrepancy == null) {
                    mismatches.add(new Mismatch(key, expected, produced));
                } else if (!discrepancy.reference().equals(expected) || !discrepancy.engine().equals(produced)) {
                    mismatches.add(new Mismatch(key, expected, produced));
                    stale.add(new Stale(discrepancy, "listed as reference '" + discrepancy.reference()
                            + "' / engine '" + discrepancy.engine() + "', which no longer matches"));
                }
            }
        }
        for (KnownDiscrepancy d : known) {
            if (!seen.contains(d.key())) {
                stale.add(new Stale(d, "the form is not in the reference"));
            }
        }
        return new Result(compared, mismatches, stale);
    }
}
