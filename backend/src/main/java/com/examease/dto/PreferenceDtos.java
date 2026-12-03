package com.examease.dto;

import com.examease.entity.StudyPeriod;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public final class PreferenceDtos {

    private PreferenceDtos() {
    }

    public record PreferenceRequest(
            @Min(value = 0, message = "Daily hours cannot be negative")
            @Max(value = 16, message = "Daily hours cannot exceed 16") double dailyStudyHours,
            @Min(value = 0) @Max(value = 16) double weekendStudyHours,
            @NotNull @JsonFormat(pattern = "HH:mm") LocalTime preferredStartTime,
            @NotNull @JsonFormat(pattern = "HH:mm") LocalTime preferredEndTime,
            @Min(30) @Max(180) int sessionLengthMinutes,
            @Min(5) @Max(60) int breakDurationMinutes,
            @Min(0) @Max(7) int revisionDaysBeforeExam,
            boolean includeWeekends,
            @Min(0) @Max(180) int reminderMinutesBefore,
            boolean notificationsEnabled,
            @NotNull StudyPeriod preferredStudyPeriod
    ) {
    }

    public record PreferenceResponse(
            Long id,
            double dailyStudyHours,
            double weekendStudyHours,
            @JsonFormat(pattern = "HH:mm") LocalTime preferredStartTime,
            @JsonFormat(pattern = "HH:mm") LocalTime preferredEndTime,
            int sessionLengthMinutes,
            int breakDurationMinutes,
            int revisionDaysBeforeExam,
            boolean includeWeekends,
            int reminderMinutesBefore,
            boolean notificationsEnabled,
            StudyPeriod preferredStudyPeriod
    ) {
    }
}
