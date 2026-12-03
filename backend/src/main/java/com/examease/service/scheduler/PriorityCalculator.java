package com.examease.service.scheduler;

import com.examease.entity.Exam;
import com.examease.entity.StudentPreferences;
import com.examease.entity.Subject;
import com.examease.service.ColorPalette;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * PRIORITY CALCULATOR
 * -------------------
 * Gives every subject a numeric score for a given day. A higher score means
 * "study this subject first today".
 *
 * The score is built from five understandable factors:
 *
 *  1. Urgency      – grows exponentially as the exam gets closer.
 *                    urgency = 1 + 10 * e^(-daysLeft / 5)
 *  2. Importance   – HIGH 1.5, MEDIUM 1.0, LOW 0.7
 *  3. Difficulty   – DIFFICULT 1.4, MODERATE 1.1, EASY 0.9
 *  4. Preparation gap – 1 + (100 - preparation%) / 100   (1.0 .. 2.0)
 *  5. Confidence gap  – 1 + (5 - confidence) / 5 * 0.4   (1.0 .. 1.4)
 *
 *  score = 100 * urgency * importance * difficulty * prepGap * confidenceGap
 *
 * The raw number is not shown as marks anywhere; it is only used to compare
 * subjects against each other. The reasons list is shown in the UI so the
 * student can understand WHY a subject was prioritised.
 */
@Component
public class PriorityCalculator {

    public PriorityResult calculate(Subject subject,
                                    Exam exam,
                                    LocalDate day,
                                    StudentPreferences preferences,
                                    int daysSinceLastStudy,
                                    boolean isNextExam) {

        long daysLeft = Math.max(ChronoUnit.DAYS.between(day, exam.getExamDate()), 0);

        double preparation = subject.getPreparationPercent();
        int remaining = subject.getRemainingChapters();

        // 1. Urgency – exponential ramp towards the exam date.
        double urgency = 1.0 + 10.0 * Math.exp(-daysLeft / 5.0);

        // 2. Importance + 3. Difficulty (enum weights keep this readable).
        double importance = subject.getImportance().getWeight();
        double difficulty = subject.getDifficulty().getWeight();

        // 4. Preparation gap – less prepared => bigger gap => higher priority.
        double prepGap = 1.0 + (100.0 - preparation) / 100.0;

        // 5. Confidence gap – low confidence => more study time needed.
        double confidenceGap = 1.0 + ((5 - subject.getConfidenceLevel()) / 5.0) * 0.4;

        double score = 100.0 * urgency * importance * difficulty * prepGap * confidenceGap;

        // Subjects that were not studied for a while get a fairness boost,
        // so later exams still receive some preparation time.
        double idleBoost = 1.0 + Math.min(daysSinceLastStudy, 4) * 0.10;
        score *= idleBoost;

        // The very next exam gets an extra push (keeps focus after a paper).
        if (isNextExam && daysLeft <= 4) {
            score *= 1.45;
        }

        // How many hours per day this subject ideally needs.
        double remainingRatio = subject.getTotalChapters() > 0
                ? (double) remaining / subject.getTotalChapters()
                : 1.0;
        double hoursNeeded = subject.getExpectedStudyHours() * Math.max(remainingRatio, 0.25) * prepGap;
        double recommendedDaily = hoursNeeded / Math.max(daysLeft, 1);
        // Never demand more than 60% of the student's daily capacity.
        double cap = Math.max(0.75, preferences.getDailyStudyHours() * 0.6);
        recommendedDaily = clamp(recommendedDaily, 0.5, cap);

        List<String> reasons = new ArrayList<>();
        if (daysLeft <= 2) {
            reasons.add(daysLeft == 0 ? "Exam is today" : "Exam in " + daysLeft + " day(s)");
        } else if (daysLeft <= 5) {
            reasons.add("Exam in " + daysLeft + " days");
        } else if (isNextExam) {
            reasons.add("Your next examination");
        }
        if (subject.getImportance().name().equals("HIGH")) reasons.add("High importance");
        if (subject.getDifficulty().name().equals("DIFFICULT")) reasons.add("Difficult subject");
        if (preparation < 50) reasons.add(String.format("%.0f%% prepared", preparation));
        if (remaining > 0) reasons.add(remaining + " chapter(s) left");
        if (daysLeft <= preferences.getRevisionDaysBeforeExam()) reasons.add("Revision window");

        return new PriorityResult(
                subject.getId(),
                subject.getSubjectName(),
                subject.getSubjectCode(),
                ColorPalette.forId(subject.getId()),
                daysLeft,
                Math.round(score * 10.0) / 10.0,
                Math.round(recommendedDaily * 10.0) / 10.0,
                preparation,
                remaining,
                reasons
        );
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
