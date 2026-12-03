package com.examease.service.scheduler;

import com.examease.entity.SessionType;

import java.time.LocalDate;
import java.time.LocalTime;

/** One planned slot produced by StudyScheduler (not yet saved). */
public record ScheduledSlot(
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        int durationMinutes,
        Long subjectId,
        String subjectName,
        SessionType type,
        String notes
) {
}
