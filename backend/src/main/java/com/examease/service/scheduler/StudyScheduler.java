package com.examease.service.scheduler;

import com.examease.entity.Exam;
import com.examease.entity.SessionType;
import com.examease.entity.StudentPreferences;
import com.examease.entity.Subject;
import com.examease.entity.StudyPeriod;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * STUDY SCHEDULER
 * ---------------
 * Pure Java algorithm. It receives data, returns slots – no database code here,
 * which makes it easy to unit test (see StudySchedulerTest).
 *
 * Day-by-day loop:
 *   for each day from startDate to the last exam:
 *      - skip exam days (rest / exam) and weekends if disabled
 *      - build the eligible list: exams strictly AFTER this day,
 *        so nothing is ever scheduled after a paper
 *      - calculate a priority score for every eligible subject
 *      - pick session blocks one at a time, always for the subject with the
 *        highest "score / (alreadyAllocated + 1)"  (fair weighted allocation)
 *      - stop when the daily hour budget or the time window is exhausted
 *      - insert breaks between blocks and revision blocks near the exam
 */
@Component
public class StudyScheduler {

    private final PriorityCalculator priorityCalculator;

    public StudyScheduler(PriorityCalculator priorityCalculator) {
        this.priorityCalculator = priorityCalculator;
    }

    public List<ScheduledSlot> buildPlan(List<Subject> subjects,
                                         Map<Long, Exam> examBySubject,
                                         StudentPreferences prefs,
                                         LocalDate startDate) {

        // Only subjects that have an exam and a future exam date are schedulable.
        List<Subject> eligibleSubjects = subjects.stream()
                .filter(s -> examBySubject.containsKey(s.getId()))
                .filter(s -> !examBySubject.get(s.getId()).getExamDate().isBefore(startDate))
                .toList();

        if (eligibleSubjects.isEmpty()) {
            return List.of();
        }

        LocalDate lastExamDate = eligibleSubjects.stream()
                .map(s -> examBySubject.get(s.getId()).getExamDate())
                .max(Comparator.naturalOrder())
                .orElse(startDate);

        // Most recent study day per subject (0 = never studied in this plan).
        Map<Long, Integer> daysSinceStudy = new HashMap<>();
        eligibleSubjects.forEach(s -> daysSinceStudy.put(s.getId(), 3));

        int sessionLength = clamp(prefs.getSessionLengthMinutes(), 30, 90);
        int breakMinutes = clamp(prefs.getBreakDurationMinutes(), 5, 60);
        LocalTime windowStart = adjustedStart(prefs);
        LocalTime windowEnd = prefs.getPreferredEndTime();

        List<ScheduledSlot> slots = new ArrayList<>();
        Map<Long, LocalDate> lastStudiedOn = new HashMap<>();

        LocalDate day = startDate;
        while (!day.isAfter(lastExamDate)) {

            LocalDate currentDay = day;

            Optional<Exam> examToday = eligibleSubjects.stream()
                    .map(s -> examBySubject.get(s.getId()))
                    .filter(e -> e.getExamDate().equals(currentDay))
                    .findFirst();

            boolean weekend = day.getDayOfWeek() == DayOfWeek.SATURDAY
                    || day.getDayOfWeek() == DayOfWeek.SUNDAY;

            // Exam day -> no study blocks. Weekend -> only if the student allowed it.
            if (examToday.isPresent() || (weekend && !prefs.isIncludeWeekends())) {
                day = day.plusDays(1);
                continue;
            }

            // Subjects whose exam is still ahead on this day.
            List<Subject> todaySubjects = eligibleSubjects.stream()
                    .filter(s -> examBySubject.get(s.getId()).getExamDate().isAfter(currentDay))
                    .toList();

            if (todaySubjects.isEmpty()) {
                day = day.plusDays(1);
                continue;
            }

            Exam nextExam = examBySubject.values().stream()
                    .filter(e -> e.getExamDate().isAfter(currentDay))
                    .min(Comparator.comparing(Exam::getExamDate))
                    .orElse(null);

            // ---- 1. Score every eligible subject ------------------------------
            Map<Long, PriorityResult> scores = new LinkedHashMap<>();
            Map<Long, Double> effectiveWeight = new LinkedHashMap<>();

            for (Subject subject : todaySubjects) {
                int idle = daysSinceStudy.getOrDefault(subject.getId(), 3);
                boolean isNext = nextExam != null
                        && nextExam.getSubject().getId().equals(subject.getId());
                PriorityResult result = priorityCalculator.calculate(
                        subject, examBySubject.get(subject.getId()), currentDay,
                        prefs, idle, isNext);
                scores.put(subject.getId(), result);

                double weight = result.score();

                // Rotation: the subject that dominated yesterday gets a small
                // penalty so the timetable does not repeat the same subject.
                LocalDate last = lastStudiedOn.get(subject.getId());
                if (last != null && last.equals(currentDay.minusDays(1))) {
                    weight *= 0.75;
                }
                // Fairness: long time without study -> boost.
                weight *= 1.0 + Math.min(idle, 4) * 0.10;

                effectiveWeight.put(subject.getId(), weight);
            }

            // ---- 2. Daily budget -------------------------------------------
            double dailyHours = weekend ? prefs.getWeekendStudyHours() : prefs.getDailyStudyHours();
            int budgetMinutes = (int) Math.round(dailyHours * 60);
            int windowMinutes = minutesBetween(windowStart, windowEnd);
            budgetMinutes = Math.min(budgetMinutes, windowMinutes);

            if (budgetMinutes < sessionLength) {
                day = day.plusDays(1);
                continue;
            }

            // ---- 3. Allocate blocks (weighted fair allocation) --------------
            Map<Long, Integer> allocated = new HashMap<>();
            Map<Long, Integer> perSubjectCap = new HashMap<>();
            for (Subject subject : todaySubjects) {
                PriorityResult score = scores.get(subject.getId());
                double capHours = Math.min(
                        score.recommendedDailyHours() * 1.5 + 0.5,
                        Math.max(1.0, dailyHours * 0.65));
                perSubjectCap.put(subject.getId(), Math.max(sessionLength,
                        (int) Math.round(capHours * 60)));
            }

            int remainingBudget = budgetMinutes;
            LocalTime cursor = windowStart;
            List<LocalTime[]> busy = new ArrayList<>();

            // A single-subject day may use the whole budget; otherwise each
            // subject is capped so the timetable stays balanced.
            if (todaySubjects.size() == 1) {
                perSubjectCap.put(todaySubjects.get(0).getId(), budgetMinutes);
            }

            while (remainingBudget >= sessionLength) {
                Subject chosen = null;
                double bestValue = -1;

                for (Subject subject : todaySubjects) {
                    int used = allocated.getOrDefault(subject.getId(), 0);
                    int cap = perSubjectCap.getOrDefault(subject.getId(), 60);
                    if (used + sessionLength > cap) {
                        continue; // this subject is already full for today
                    }
                    // score divided by (used blocks + 1) -> proportional fairness
                    double value = effectiveWeight.get(subject.getId()) / (used + 1.0);
                    if (value > bestValue) {
                        bestValue = value;
                        chosen = subject;
                    }
                }

                if (chosen == null) {
                    break; // every subject reached its cap for today
                }

                int block = Math.min(sessionLength, remainingBudget);

                // Find a free slot of "block" minutes inside the window.
                LocalTime start = findFreeStart(cursor, block, busy, windowEnd, breakMinutes);
                if (start == null) {
                    break;
                }
                LocalTime end = start.plusMinutes(block);

                Exam exam = examBySubject.get(chosen.getId());
                long daysLeft = ChronoUnit.DAYS.between(currentDay, exam.getExamDate());
                boolean revision = daysLeft <= prefs.getRevisionDaysBeforeExam()
                        || chosen.getRemainingChapters() == 0;

                SessionType type = revision ? SessionType.REVISION : SessionType.STUDY;
                String notes = buildNotes(chosen, revision, daysLeft);

                slots.add(new ScheduledSlot(currentDay, start, end, block,
                        chosen.getId(), chosen.getSubjectName(), type, notes));

                busy.add(new LocalTime[]{start, end});
                allocated.merge(chosen.getId(), block, Integer::sum);
                remainingBudget -= block;
                daysSinceStudy.put(chosen.getId(), 0);
                lastStudiedOn.put(chosen.getId(), currentDay);

                cursor = end.plusMinutes(breakMinutes);
            }

            // Days since last study grows by one for every subject not chosen today.
            for (Subject subject : eligibleSubjects) {
                Long id = subject.getId();
                if (!allocated.containsKey(id)) {
                    daysSinceStudy.put(id, daysSinceStudy.getOrDefault(id, 0) + 1);
                }
            }

            day = day.plusDays(1);
        }

        return slots;
    }

    /** Returns priority explanations for the first day of the plan (used by the UI). */
    public List<PriorityResult> explain(List<Subject> subjects,
                                        Map<Long, Exam> examBySubject,
                                        StudentPreferences prefs,
                                        LocalDate day) {
        List<Subject> eligible = subjects.stream()
                .filter(s -> examBySubject.containsKey(s.getId()))
                .filter(s -> examBySubject.get(s.getId()).getExamDate().isAfter(day))
                .toList();

        Exam nextExam = examBySubject.values().stream()
                .filter(e -> e.getExamDate().isAfter(day))
                .min(Comparator.comparing(Exam::getExamDate))
                .orElse(null);

        List<PriorityResult> results = new ArrayList<>();
        for (Subject subject : eligible) {
            boolean isNext = nextExam != null
                    && nextExam.getSubject().getId().equals(subject.getId());
            results.add(priorityCalculator.calculate(
                    subject, examBySubject.get(subject.getId()), day, prefs, 2, isNext));
        }
        results.sort(Comparator.comparingDouble(PriorityResult::score).reversed());
        return results;
    }

    private LocalTime findFreeStart(LocalTime earliest, int minutes,
                                    List<LocalTime[]> busy, LocalTime windowEnd, int breakMinutes) {
        LocalTime candidate = earliest;
        // Try at most 12 positions inside the day.
        for (int attempt = 0; attempt < 12; attempt++) {
            LocalTime end = candidate.plusMinutes(minutes);
            if (end.isAfter(windowEnd)) {
                return null;
            }
            boolean overlaps = false;
            for (LocalTime[] slot : busy) {
                boolean before = !end.isAfter(slot[0]);
                boolean after = !candidate.isBefore(slot[1]);
                if (!before && !after) {
                    overlaps = true;
                    candidate = slot[1].plusMinutes(breakMinutes);
                    break;
                }
            }
            if (!overlaps) {
                return candidate;
            }
        }
        return null;
    }

    private String buildNotes(Subject subject, boolean revision, long daysLeft) {
        if (revision) {
            return daysLeft == 0
                    ? "Final revision – exam today"
                    : "Revision session (" + daysLeft + " day(s) to exam)";
        }
        if (subject.getRemainingChapters() > 0) {
            return "Complete remaining chapters (" + subject.getRemainingChapters() + " left)";
        }
        return "Practice questions and strengthen weak topics";
    }

    private LocalTime adjustedStart(StudentPreferences prefs) {
        LocalTime start = prefs.getPreferredStartTime();
        StudyPeriod period = prefs.getPreferredStudyPeriod();
        if (period == StudyPeriod.AFTERNOON) {
            LocalTime afternoon = LocalTime.of(13, 0);
            return start.isBefore(afternoon) ? afternoon : start;
        }
        if (period == StudyPeriod.EVENING) {
            LocalTime evening = LocalTime.of(17, 0);
            return start.isBefore(evening) ? evening : start;
        }
        return start;
    }

    private int minutesBetween(LocalTime from, LocalTime to) {
        if (!to.isAfter(from)) return 0;
        return (int) ChronoUnit.MINUTES.between(from, to);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
