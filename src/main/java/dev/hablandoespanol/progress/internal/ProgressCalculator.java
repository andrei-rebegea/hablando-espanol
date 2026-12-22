package dev.hablandoespanol.progress.internal;

import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
import dev.hablandoespanol.dele.DeleExam;
import dev.hablandoespanol.dele.DeleLevel;
import dev.hablandoespanol.dele.DeleStructure;
import dev.hablandoespanol.dele.DeleTest;
import dev.hablandoespanol.dele.Skill;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.progress.LessonSession;
import dev.hablandoespanol.progress.LevelHours;
import dev.hablandoespanol.progress.ProgressStatistics;
import dev.hablandoespanol.progress.ProgressStatistics.Status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import static dev.hablandoespanol.progress.ProgressStatistics.CONSISTENCY_DAYS;
import static dev.hablandoespanol.progress.ProgressStatistics.PACE_DAYS;

/** Computes {@link ProgressStatistics} from a profile and its sessions. A pure function of its inputs. */
public final class ProgressCalculator {

    private final Curriculum curriculum;
    private final DeleStructure dele;
    private final LevelHours hours;

    public ProgressCalculator(Curriculum curriculum, DeleStructure dele, LevelHours hours) {
        this.curriculum = curriculum;
        this.dele = dele;
        this.hours = hours;
    }

    public ProgressStatistics compute(Profile profile, List<LessonSession> sessions, LocalDate today, ZoneId zone) {
        LocalDate paceStart = today.minusDays(PACE_DAYS - 1);
        LocalDate consistencyStart = today.minusDays(CONSISTENCY_DAYS - 1);

        int lessonsToday = 0;
        int paceLessons = 0;
        Set<LocalDate> activeDays = new HashSet<>();
        int counted = 0;
        DeleExam exam = dele.exam(DeleLevel.valueOf(profile.targetLevel().name()));
        Map<Integer, Integer> groups = new TreeMap<>();
        exam.tests().forEach(t -> groups.put(t.group(), 0));

        for (LessonSession s : sessions) {
            LocalDate day = s.finishedAt().atZone(zone).toLocalDate();
            if (day.equals(today)) {
                lessonsToday++;
            }
            if (!day.isBefore(paceStart) && !day.isAfter(today)) {
                paceLessons++;
            }
            Optional<Lesson> lesson = curriculum.lesson(s.lessonId());
            boolean recent = !day.isBefore(consistencyStart) && !day.isAfter(today);
            if (recent) {
                activeDays.add(day);
                lesson.flatMap(l -> group(l, exam)).ifPresent(g -> groups.merge(g, 1, Integer::sum));
            }
            if (lesson.isPresent() && !profile.currentLevel().isAbove(lesson.get().level())) {
                counted++;
            }
        }

        int estimatedHours = hours.between(profile.currentLevel(), profile.targetLevel());
        int estimatedLessons = LevelHours.lessonsFor(estimatedHours);
        int remaining = Math.max(0, estimatedLessons - counted);
        long daysLeft = ChronoUnit.DAYS.between(today, profile.targetDate());
        double average = (double) paceLessons / PACE_DAYS;
        Double recentPace = sessions.isEmpty() ? null : average;
        Double neededPace = daysLeft > 0 ? (double) remaining / daysLeft : null;

        Status status;
        if (remaining == 0) {
            status = Status.ESTIMATE_REACHED;
        } else if (neededPace == null) {
            status = Status.DATE_PASSED;
        } else if (recentPace == null) {
            status = Status.NO_RECENT_PACE;
        } else {
            status = recentPace >= neededPace ? Status.ON_TRACK : Status.BEHIND;
        }

        Map<Integer, List<Skill>> groupSkills = new TreeMap<>();
        Map<Integer, List<Skill>> unpractised = new TreeMap<>();
        groups.forEach((g, n) -> {
            List<Skill> skills = exam.group(g).stream().map(DeleTest::primarySkill).toList();
            groupSkills.put(g, skills);
            if (n == 0) {
                unpractised.put(g, skills);
            }
        });

        return new ProgressStatistics(lessonsToday, average, activeDays.size(), sessions.size(), estimatedHours,
                estimatedLessons, counted, remaining, daysLeft, neededPace, recentPace, status, groups, groupSkills,
                unpractised);
    }

    /**
     * The grading group a lesson practises for an exam: from a DELE task of that level when the lesson has one,
     * otherwise from the test whose primary skill is the lesson's skill.
     */
    static Optional<Integer> group(Lesson lesson, DeleExam exam) {
        String prefix = exam.level().name() + ".";
        for (String taskId : lesson.deleTasks()) {
            if (taskId.startsWith(prefix)) {
                String testId = taskId.split("\\.")[1];
                Optional<DeleTest> test = exam.test(testId);
                if (test.isPresent()) {
                    return Optional.of(test.get().group());
                }
            }
        }
        return exam.tests().stream().filter(t -> t.primarySkill() == lesson.skill()).map(DeleTest::group).findFirst();
    }
}
