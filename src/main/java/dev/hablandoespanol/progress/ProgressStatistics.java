package dev.hablandoespanol.progress;

import dev.hablandoespanol.dele.Skill;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Statistics of one profile, computed for "today".
 *
 * @param lessonsToday         lessons finished today
 * @param averagePerDay        lessons per day over the last {@value #PACE_DAYS} days (today included)
 * @param activeDays           days with at least one finished lesson in the last {@value #CONSISTENCY_DAYS} days
 * @param totalSessions        all lessons ever finished by the profile
 * @param estimatedHours       estimated hours from the current level to the target
 * @param estimatedLessons     the same as lessons of 30 minutes
 * @param countedLessons       finished lessons that count towards the target (lessons at or above the current level)
 * @param remainingLessons     estimated lessons still needed (never negative)
 * @param daysLeft             days until the target date (0 or less when it has passed)
 * @param neededPace           remaining lessons per day left, or {@code null} when the date has passed
 * @param recentPace           the average per day, or {@code null} for a learner without any finished lesson
 * @param status               the verdict
 * @param groupLessons         lessons of the last {@value #CONSISTENCY_DAYS} days per DELE grading group of the target
 * @param groupSkills          the skills each grading group of the target level assesses
 * @param unpractisedGroups    grading groups without practice in that period, with the skills they assess
 */
public record ProgressStatistics(int lessonsToday, double averagePerDay, int activeDays, int totalSessions,
                                 int estimatedHours, int estimatedLessons, int countedLessons, int remainingLessons,
                                 long daysLeft, Double neededPace, Double recentPace, Status status,
                                 Map<Integer, Integer> groupLessons, Map<Integer, List<Skill>> groupSkills,
                                 Map<Integer, List<Skill>> unpractisedGroups) {

    public static final int PACE_DAYS = 14;
    public static final int CONSISTENCY_DAYS = 28;

    public enum Status {
        /** The recent pace is at least the needed pace. */
        ON_TRACK,
        /** The recent pace is below the needed pace. */
        BEHIND,
        /** No finished lesson yet: there is no recent pace. */
        NO_RECENT_PACE,
        /** The estimated lessons are done. */
        ESTIMATE_REACHED,
        /** The target date is today or has passed. */
        DATE_PASSED
    }

    public ProgressStatistics {
        groupLessons = Map.copyOf(groupLessons);
        groupSkills = Map.copyOf(groupSkills);
        unpractisedGroups = Map.copyOf(unpractisedGroups);
    }

    public Set<Integer> groups() {
        return new java.util.TreeSet<>(groupLessons.keySet());
    }
}
