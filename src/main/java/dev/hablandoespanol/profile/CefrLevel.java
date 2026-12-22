package dev.hablandoespanol.profile;

/** Levels of the Common European Framework of Reference, as far as this application uses them. */
public enum CefrLevel {
    A1, A2, B1, B2, C1;

    /** Whether a learner can choose this level as their self-assessed current level (A1 to B2). */
    public boolean allowedAsCurrent() {
        return this != C1;
    }

    /** Whether a learner can choose this level as a target (B1 to C1). */
    public boolean allowedAsTarget() {
        return compareTo(B1) >= 0;
    }

    public boolean isAbove(CefrLevel other) {
        return compareTo(other) > 0;
    }
}
