package com.examease.service.scheduler;

import java.util.List;

/**
 * Result of the priority calculation for ONE subject on ONE day.
 * A Java record is immutable, which makes the scheduler deterministic and thread-safe.
 */
public record PriorityResult(
        Long subjectId,
        String subjectName,
        String subjectCode,
        String color,
        long daysUntilExam,
        double score,
        double recommendedDailyHours,
        double preparationPercent,
        int remainingChapters,
        List<String> reasons
) {
}
