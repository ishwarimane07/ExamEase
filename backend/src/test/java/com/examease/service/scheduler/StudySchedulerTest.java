package com.examease.service.scheduler;

import com.examease.entity.Difficulty;
import com.examease.entity.Exam;
import com.examease.entity.Importance;
import com.examease.entity.SessionType;
import com.examease.entity.StudentPreferences;
import com.examease.entity.Subject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the core scheduling algorithm.
 * No Spring context and no database: pure Java in, slots out.
 */
class StudySchedulerTest {

    private StudyScheduler scheduler;
    private LocalDate monday;

    @BeforeEach
    void setUp() {
        scheduler = new StudyScheduler(new PriorityCalculator());
        // A Monday, so weekend behaviour is deterministic.
        monday = LocalDate.of(2026, 11, 16);
    }

    private StudentPreferences preferences() {
        StudentPreferences prefs = new StudentPreferences();
        prefs.setDailyStudyHours(4);
        prefs.setWeekendStudyHours(5);
        prefs.setPreferredStartTime(LocalTime.of(8, 0));
        prefs.setPreferredEndTime(LocalTime.of(22, 0));
        prefs.setSessionLengthMinutes(60);
        prefs.setBreakDurationMinutes(15);
        prefs.setRevisionDaysBeforeExam(2);
        prefs.setIncludeWeekends(true);
        prefs.setPreferredStudyPeriod(com.examease.entity.StudyPeriod.MORNING);
        return prefs;
    }

    private Subject subject(long id, String code, int total, int completed, Importance importance,
                            Difficulty difficulty, int confidence, double expectedHours) {
        Subject subject = new Subject();
        subject.setId(id);
        subject.setSubjectName("Subject " + code);
        subject.setSubjectCode(code);
        subject.setTotalChapters(total);
        subject.setCompletedChapters(completed);
        subject.setImportance(importance);
        subject.setDifficulty(difficulty);
        subject.setConfidenceLevel(confidence);
        subject.setExpectedStudyHours(expectedHours);
        return subject;
    }

    private Exam exam(Subject subject, LocalDate date) {
        Exam exam = new Exam();
        exam.setId(subject.getId());
        exam.setSubject(subject);
        exam.setExamDate(date);
        exam.setStartTime(LocalTime.of(9, 0));
        exam.setEndTime(LocalTime.of(12, 0));
        return exam;
    }

    @Test
    @DisplayName("Never schedules study blocks on an exam day")
    void doesNotScheduleOnExamDay() {
        Subject ds = subject(1, "CS201", 10, 4, Importance.HIGH, Difficulty.DIFFICULT, 3, 30);
        LocalDate examDay = monday.plusDays(3);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(ds.getId(), exam(ds, examDay));

        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(ds), exams, preferences(), monday);

        assertThat(slots).isNotEmpty();
        assertThat(slots).noneMatch(slot -> slot.date().equals(examDay));
    }

    @Test
    @DisplayName("Never schedules anything after the last exam")
    void doesNotScheduleAfterLastExam() {
        Subject ds = subject(1, "CS201", 10, 4, Importance.HIGH, Difficulty.DIFFICULT, 3, 30);
        LocalDate examDay = monday.plusDays(5);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(ds.getId(), exam(ds, examDay));

        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(ds), exams, preferences(), monday);

        assertThat(slots).isNotEmpty();
        assertThat(slots).allMatch(slot -> !slot.date().isAfter(examDay));
        assertThat(slots).noneMatch(slot -> slot.date().equals(examDay));
    }

    @Test
    @DisplayName("Keeps every day inside the daily hour budget and time window")
    void respectsDailyBudgetAndWindow() {
        Subject ds = subject(1, "CS201", 10, 4, Importance.HIGH, Difficulty.DIFFICULT, 3, 30);
        Subject dbms = subject(2, "CS202", 8, 5, Importance.HIGH, Difficulty.MODERATE, 4, 20);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(ds.getId(), exam(ds, monday.plusDays(6)));
        exams.put(dbms.getId(), exam(dbms, monday.plusDays(12)));

        StudentPreferences prefs = preferences();
        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(ds, dbms), exams, prefs, monday);

        Map<LocalDate, Integer> minutesPerDay = new HashMap<>();
        for (ScheduledSlot slot : slots) {
            minutesPerDay.merge(slot.date(), slot.durationMinutes(), Integer::sum);
            assertThat(slot.startTime()).isAfterOrEqualTo(LocalTime.of(8, 0));
            assertThat(slot.endTime()).isBeforeOrEqualTo(LocalTime.of(22, 0));
            assertThat(slot.durationMinutes()).isEqualTo(60);
        }
        assertThat(minutesPerDay.entrySet())
                .allMatch(entry -> {
                    boolean weekend = entry.getKey().getDayOfWeek() == DayOfWeek.SATURDAY
                            || entry.getKey().getDayOfWeek() == DayOfWeek.SUNDAY;
                    int budget = weekend ? 5 * 60 : 4 * 60;
                    return entry.getValue() <= budget;
                });
    }

    @Test
    @DisplayName("Weekends are skipped when the student disables them")
    void skipsWeekendsWhenDisabled() {
        Subject ds = subject(1, "CS201", 10, 4, Importance.HIGH, Difficulty.DIFFICULT, 3, 30);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(ds.getId(), exam(ds, monday.plusDays(8)));

        StudentPreferences prefs = preferences();
        prefs.setIncludeWeekends(false);

        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(ds), exams, prefs, monday);

        assertThat(slots).isNotEmpty();
        assertThat(slots).noneMatch(slot ->
                slot.date().getDayOfWeek() == DayOfWeek.SATURDAY
                        || slot.date().getDayOfWeek() == DayOfWeek.SUNDAY);
    }

    @Test
    @DisplayName("Uses extra weekend hours when weekends are enabled")
    void allowsMoreMinutesOnWeekend() {
        Subject ds = subject(1, "CS201", 10, 4, Importance.HIGH, Difficulty.DIFFICULT, 3, 30);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(ds.getId(), exam(ds, monday.plusDays(9)));

        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(ds), exams, preferences(), monday);

        int weekendMinutes = slots.stream()
                .filter(slot -> slot.date().getDayOfWeek() == DayOfWeek.SATURDAY)
                .mapToInt(ScheduledSlot::durationMinutes)
                .sum();
        assertThat(weekendMinutes).isEqualTo(5 * 60);
    }

    @Test
    @DisplayName("Adds revision sessions during the revision window")
    void createsRevisionSessionsNearExam() {
        Subject ds = subject(1, "CS201", 10, 6, Importance.HIGH, Difficulty.DIFFICULT, 3, 10);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(ds.getId(), exam(ds, monday.plusDays(4)));

        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(ds), exams, preferences(), monday);

        assertThat(slots).anyMatch(slot -> slot.type() == SessionType.REVISION);
        assertThat(slots.stream()
                .filter(slot -> slot.type() == SessionType.REVISION)
                .allMatch(slot -> !slot.date().isBefore(monday.plusDays(2)))).isTrue();
    }

    @Test
    @DisplayName("Gives both subjects time instead of only the most urgent one")
    void allocatesTimeFairlyAcrossSubjects() {
        Subject urgent = subject(1, "CS201", 10, 4, Importance.HIGH, Difficulty.DIFFICULT, 3, 30);
        Subject later = subject(2, "CS202", 8, 5, Importance.MEDIUM, Difficulty.MODERATE, 4, 20);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(urgent.getId(), exam(urgent, monday.plusDays(3)));
        exams.put(later.getId(), exam(later, monday.plusDays(20)));

        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(urgent, later), exams, preferences(), monday);

        assertThat(slots).anyMatch(slot -> slot.subjectId().equals(urgent.getId()));
        assertThat(slots).anyMatch(slot -> slot.subjectId().equals(later.getId()));
    }

    @Test
    @DisplayName("Returns no slots when no subject has an upcoming exam")
    void returnsEmptyForNoUpcomingExam() {
        Subject ds = subject(1, "CS201", 10, 4, Importance.HIGH, Difficulty.DIFFICULT, 3, 30);

        List<ScheduledSlot> slots = scheduler.buildPlan(List.of(ds), Map.of(), preferences(), monday);

        assertThat(slots).isEmpty();
    }

    @Test
    @DisplayName("Attention scores explain why a subject is prioritised")
    void explainsPrioritiesInDescendingOrder() {
        Subject urgent = subject(1, "CS201", 10, 2, Importance.HIGH, Difficulty.DIFFICULT, 2, 30);
        Subject later = subject(2, "CS202", 8, 6, Importance.LOW, Difficulty.EASY, 5, 10);

        Map<Long, Exam> exams = new HashMap<>();
        exams.put(urgent.getId(), exam(urgent, monday.plusDays(2)));
        exams.put(later.getId(), exam(later, monday.plusDays(30)));

        List<PriorityResult> results = scheduler.explain(List.of(urgent, later), exams, preferences(), monday);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).subjectId()).isEqualTo(urgent.getId());
        assertThat(results.get(0).score()).isGreaterThan(results.get(1).score());
        assertThat(results.get(0).reasons()).isNotEmpty();
    }
}
