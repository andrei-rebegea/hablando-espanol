package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.drills.CheckResult;
import dev.hablandoespanol.drills.Drill;
import dev.hablandoespanol.drills.DrillItem;
import dev.hablandoespanol.drills.Outcome;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** One learner's attempt at a drill: the items and the answers so far. Kept in the HTTP session. */
public final class DrillAttempt implements Serializable {

    /** An item with its checked answer. */
    public record Answered(DrillItem item, CheckResult result) implements Serializable {
    }

    private final long profileId;
    private final Drill drill;
    private final Instant startedAt;
    private final List<CheckResult> results = new ArrayList<>();

    DrillAttempt(long profileId, Drill drill, Instant startedAt) {
        this.profileId = profileId;
        this.drill = Objects.requireNonNull(drill);
        this.startedAt = Objects.requireNonNull(startedAt);
    }

    public long profileId() {
        return profileId;
    }

    public Drill drill() {
        return drill;
    }

    public String lessonId() {
        return drill.lessonId();
    }

    public Instant startedAt() {
        return startedAt;
    }

    public boolean finished() {
        return results.size() == drill.items().size();
    }

    /** The item waiting for an answer. */
    public DrillItem current() {
        if (finished()) {
            throw new IllegalStateException("The drill is finished");
        }
        return drill.items().get(results.size());
    }

    void record(CheckResult result) {
        current();
        results.add(result);
    }

    public List<Answered> answered() {
        List<Answered> list = new ArrayList<>(results.size());
        for (int i = 0; i < results.size(); i++) {
            list.add(new Answered(drill.items().get(i), results.get(i)));
        }
        return list;
    }

    public int count(Outcome outcome) {
        return (int) results.stream().filter(r -> r.outcome() == outcome).count();
    }

    public int correct() {
        return count(Outcome.CORRECT);
    }

    public int accentOnly() {
        return count(Outcome.ACCENT_ONLY);
    }

    public int otherForm() {
        return count(Outcome.OTHER_FORM);
    }

    public int wrong() {
        return count(Outcome.WRONG);
    }

    public Map<Outcome, Integer> counts() {
        return java.util.Arrays.stream(Outcome.values())
                .collect(Collectors.toMap(Function.identity(), this::count, (a, b) -> a,
                        () -> new java.util.EnumMap<>(Outcome.class)));
    }
}
