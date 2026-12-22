package dev.hablandoespanol.progress;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.internal.CurriculumLoader;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.dele.Skill;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.progress.ProgressStatistics.Status;
import dev.hablandoespanol.progress.internal.ProgressCalculator;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Scenarios of the learning-progress spec on the pure statistics computation. */
class ProgressCalculatorTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);
    private static final DeleStructure DELE = DeleStructure.loadDefault();
    private static final Curriculum CURRICULUM = new CurriculumLoader(new ConjugationEngine(), DELE).loadDefault();
    private static final LevelHours HOURS = new LevelHours(100, 200, 200, 200);
    private static final ProgressCalculator CALCULATOR = new ProgressCalculator(CURRICULUM, DELE, HOURS);

    private static Profile profile(CefrLevel current, CefrLevel target, LocalDate date) {
        return new Profile(1L, "Andrei", current, target, date, true, Instant.parse("2026-01-01T00:00:00Z"));
    }

    private static Profile andrei() {
        return profile(CefrLevel.A2, CefrLevel.B2, TODAY.plusDays(350));
    }

    /** {@code count} sessions of lesson a2-01 finished on the day {@code daysAgo} before today, at 18:00. */
    private static List<LessonSession> on(int daysAgo, int count) {
        List<LessonSession> list = new ArrayList<>();
        Instant at = TODAY.minusDays(daysAgo).atTime(LocalTime.of(18, 0)).atZone(ZONE).toInstant();
        for (int i = 0; i < count; i++) {
            list.add(new LessonSession(null, 1L, "a2-01", at.minusSeconds(1800), at, 15, 0, 0, 0));
        }
        return list;
    }

    private static ProgressStatistics compute(Profile profile, List<LessonSession> sessions) {
        return CALCULATOR.compute(profile, sessions, TODAY, ZONE);
    }

    @Test
    void averageOver14Days() {
        List<LessonSession> sessions = new ArrayList<>(on(0, 2));
        for (int d = 1; d <= 13; d++) {
            sessions.addAll(on(d, d <= 6 ? 2 : 1));    // 12 + 7 = 19, plus 2 today = 21
        }
        sessions.addAll(on(14, 5));                    // outside the 14-day window
        ProgressStatistics s = compute(andrei(), sessions);
        assertThat(s.lessonsToday()).isEqualTo(2);
        assertThat(s.averagePerDay()).isEqualTo(1.5);
    }

    @Test
    void activeDays() {
        List<LessonSession> sessions = new ArrayList<>();
        for (int d = 0; d < 20; d++) {
            sessions.addAll(on(d, d % 3 == 0 ? 2 : 1));
        }
        sessions.addAll(on(28, 1));                    // outside the 28-day window
        assertThat(compute(andrei(), sessions).activeDays()).isEqualTo(20);
    }

    @Test
    void hoursNeededFromA2ToB2() {
        ProgressStatistics s = compute(andrei(), List.of());
        assertThat(s.estimatedHours()).isEqualTo(400);
        assertThat(s.estimatedLessons()).isEqualTo(800);
        assertThat(HOURS.between(CefrLevel.A1, CefrLevel.C1)).isEqualTo(700);
    }

    /** 100 counted sessions (700 still needed), {@code recent} of them in the last 14 days. */
    private static List<LessonSession> hundredSessions(int recent) {
        List<LessonSession> sessions = new ArrayList<>();
        for (int i = 0; i < recent; i++) {
            sessions.addAll(on(i % 14, 1));
        }
        sessions.addAll(on(40, 100 - recent));
        return sessions;
    }

    @Test
    void onTrack() {
        ProgressStatistics s = compute(andrei(), hundredSessions(29));
        assertThat(s.remainingLessons()).isEqualTo(700);
        assertThat(s.daysLeft()).isEqualTo(350);
        assertThat(s.neededPace()).isEqualTo(2.0);
        assertThat(s.recentPace()).isCloseTo(2.1, within(0.05));
        assertThat(s.status()).isEqualTo(Status.ON_TRACK);
    }

    @Test
    void behind() {
        ProgressStatistics s = compute(andrei(), hundredSessions(17));
        assertThat(s.neededPace()).isEqualTo(2.0);
        assertThat(s.recentPace()).isCloseTo(1.2, within(0.05));
        assertThat(s.status()).isEqualTo(Status.BEHIND);
    }

    @Test
    void newLearner() {
        ProgressStatistics s = compute(andrei(), List.of());
        assertThat(s.status()).isEqualTo(Status.NO_RECENT_PACE);
        assertThat(s.recentPace()).isNull();
        assertThat(s.neededPace()).isCloseTo(800.0 / 350, within(1e-9));
    }

    @Test
    void oneGroupNotPractised() {
        List<LessonSession> sessions = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            sessions.addAll(on(i % 28, 1));
        }
        ProgressStatistics s = compute(andrei(), sessions);
        assertThat(s.groupLessons()).containsEntry(1, 30).containsEntry(2, 0);
        assertThat(s.unpractisedGroups()).containsOnlyKeys(2);
        assertThat(s.unpractisedGroups().get(2)).containsExactly(Skill.LISTENING, Skill.SPEAKING);
    }

    @Test
    void lessonsBelowTheCurrentLevelDoNotCountTowardsTheTarget() {
        Profile b1 = profile(CefrLevel.B1, CefrLevel.B2, TODAY.plusDays(100));
        ProgressStatistics s = compute(b1, on(1, 10));      // a2-01 is an A2 lesson
        assertThat(s.countedLessons()).isZero();
        assertThat(s.remainingLessons()).isEqualTo(400);
        assertThat(s.totalSessions()).isEqualTo(10);
    }

    @Test
    void datePassedAndEstimateReached() {
        assertThat(compute(profile(CefrLevel.A2, CefrLevel.B2, TODAY), List.of()).status())
                .isEqualTo(Status.DATE_PASSED);
        Profile small = profile(CefrLevel.A2, CefrLevel.B1, TODAY.plusDays(10));
        ProgressCalculator tiny = new ProgressCalculator(CURRICULUM, DELE, new LevelHours(1, 1, 1, 1));
        assertThat(tiny.compute(small, on(0, 2), TODAY, ZONE).status()).isEqualTo(Status.ESTIMATE_REACHED);
    }

    @Test
    void dayBoundariesFollowTheTimeZone() {
        Instant lateYesterday = TODAY.atStartOfDay(ZONE).toInstant().minusSeconds(60);
        var session = new LessonSession(null, 1L, "a2-01", lateYesterday.minusSeconds(1800), lateYesterday, 15, 0, 0, 0);
        assertThat(compute(andrei(), List.of(session)).lessonsToday()).isZero();
    }
}
