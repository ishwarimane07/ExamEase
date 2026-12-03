package com.examease.service.scheduler;

import com.examease.entity.Difficulty;
import com.examease.entity.Exam;
import com.examease.entity.Importance;
import com.examease.entity.StudentPreferences;
import com.examease.entity.Subject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityCalculatorTest {

    private final PriorityCalculator calculator = new PriorityCalculator();
    private final LocalDate today = LocalDate.of(2026, 11, 16);

    private StudentPreferences preferences() {
        StudentPreferences prefs = new StudentPreferences();
        prefs.setDailyStudyHours(5);
        prefs.setRevisionDaysBeforeExam(2);
        return prefs;
    }

    private Subject subject(long id, Importance importance, Difficulty difficulty,
                            int total, int completed, int confidence, double expectedHours) {
        Subject subject = new Subject();
        subject.setId(id);
        subject.setSubjectName("Subject " + id);
        subject.setSubjectCode("CS" + id);
        subject.setImportance(importance);
        subject.setDifficulty(difficulty);
        subject.setTotalChapters(total);
        subject.setCompletedChapters(completed);
        subject.setConfidenceLevel(confidence);
        subject.setExpectedStudyHours(expectedHours);
        return subject;
    }

    private Exam exam(Subject subject, LocalDate date) {
        Exam exam = new Exam();
        exam.setSubject(subject);
        exam.setExamDate(date);
        exam.setStartTime(LocalTime.of(9, 0));
        exam.setEndTime(LocalTime.of(12, 0));
        return exam;
    }

    @Test
    @DisplayName("A closer exam produces a higher urgency score")
    void closerExamScoresHigher() {
        Subject near = subject(1, Importance.MEDIUM, Difficulty.MODERATE, 10, 5, 3, 20);
        Subject far = subject(2, Importance.MEDIUM, Difficulty.MODERATE, 10, 5, 3, 20);

        PriorityResult nearResult = calculator.calculate(
                near, exam(near, today.plusDays(2)), today, preferences(), 3, false);
        PriorityResult farResult = calculator.calculate(
                far, exam(far, today.plusDays(20)), today, preferences(), 3, false);

        assertThat(nearResult.daysUntilExam()).isEqualTo(2);
        assertThat(nearResult.score()).isGreaterThan(farResult.score());
    }

    @Test
    @DisplayName("High importance and difficult subjects score higher")
    void importanceAndDifficultyIncreaseScore() {
        Subject hard = subject(1, Importance.HIGH, Difficulty.DIFFICULT, 10, 4, 2, 25);
        Subject easy = subject(2, Importance.LOW, Difficulty.EASY, 10, 4, 2, 25);

        PriorityResult hardResult = calculator.calculate(
                hard, exam(hard, today.plusDays(10)), today, preferences(), 3, false);
        PriorityResult easyResult = calculator.calculate(
                easy, exam(easy, today.plusDays(10)), today, preferences(), 3, false);

        assertThat(hardResult.score()).isGreaterThan(easyResult.score());
        assertThat(hardResult.reasons()).contains("High importance", "Difficult subject");
    }

    @Test
    @DisplayName("Less prepared subjects get a bigger preparation gap boost")
    void lowerPreparationScoresHigher() {
        Subject behind = subject(1, Importance.MEDIUM, Difficulty.MODERATE, 10, 1, 3, 20);
        Subject ahead = subject(2, Importance.MEDIUM, Difficulty.MODERATE, 10, 9, 3, 20);

        PriorityResult behindResult = calculator.calculate(
                behind, exam(behind, today.plusDays(12)), today, preferences(), 2, false);
        PriorityResult aheadResult = calculator.calculate(
                ahead, exam(ahead, today.plusDays(12)), today, preferences(), 2, false);

        assertThat(behindResult.score()).isGreaterThan(aheadResult.score());
        assertThat(behindResult.preparationPercent()).isEqualTo(10.0);
        assertThat(behindResult.remainingChapters()).isEqualTo(9);
    }

    @Test
    @DisplayName("Recommended daily hours stay inside safe limits")
    void recommendedHoursAreCapped() {
        Subject subject = subject(1, Importance.HIGH, Difficulty.DIFFICULT, 10, 0, 1, 200);

        PriorityResult result = calculator.calculate(
                subject, exam(subject, today.plusDays(1)), today, preferences(), 3, true);

        assertThat(result.recommendedDailyHours()).isGreaterThanOrEqualTo(0.5);
        assertThat(result.recommendedDailyHours()).isLessThanOrEqualTo(5 * 0.6);
    }

    @Test
    @DisplayName("Exam-day result is marked as urgent and includes revision reason")
    void examDayReasonsAreExplicit() {
        Subject subject = subject(1, Importance.HIGH, Difficulty.MODERATE, 10, 8, 3, 15);

        PriorityResult result = calculator.calculate(
                subject, exam(subject, today), today, preferences(), 1, true);

        assertThat(result.daysUntilExam()).isZero();
        assertThat(result.reasons()).contains("Exam is today", "Revision window");
    }
}
