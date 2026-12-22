package dev.hablandoespanol.progress;

import dev.hablandoespanol.profile.CefrLevel;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Estimated study hours per level step, configurable under {@code hablando.progress.level-hours}. Defaults are
 * commonly cited guided-learning-hour figures; the application always presents them as estimates.
 */
@ConfigurationProperties("hablando.progress.level-hours")
public record LevelHours(Integer a1A2, Integer a2B1, Integer b1B2, Integer b2C1) {

    /** A finished lesson counts as this many minutes of study. */
    public static final int MINUTES_PER_LESSON = 30;

    public LevelHours {
        a1A2 = a1A2 == null ? 100 : a1A2;
        a2B1 = a2B1 == null ? 200 : a2B1;
        b1B2 = b1B2 == null ? 200 : b1B2;
        b2C1 = b2C1 == null ? 200 : b2C1;
    }

    /** The hours of the step that starts at {@code from} (A1 to A2 for A1, and so on). */
    public int stepFrom(CefrLevel from) {
        return switch (from) {
            case A1 -> a1A2;
            case A2 -> a2B1;
            case B1 -> b1B2;
            case B2 -> b2C1;
            case C1 -> throw new IllegalArgumentException("No step above C1");
        };
    }

    /** The estimated hours from one level to a higher one. */
    public int between(CefrLevel from, CefrLevel to) {
        int hours = 0;
        for (CefrLevel l = from; to.isAbove(l); l = CefrLevel.values()[l.ordinal() + 1]) {
            hours += stepFrom(l);
        }
        return hours;
    }

    public static int lessonsFor(int hours) {
        return hours * 60 / MINUTES_PER_LESSON;
    }
}
