package com.examease.dto;

import com.examease.entity.SessionStatus;
import com.examease.entity.SessionType;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class TimetableDtos {

    private TimetableDtos() {
    }

    /** Request body for POST /api/timetable/generate. All fields optional. */
    public record GenerateRequest(
            LocalDate fromDate,
            Boolean includeToday,
            Boolean replaceExisting
    ) {
    }

    public record SessionResponse(
            Long id,
            Long subjectId,
            String subjectName,
            String subjectCode,
            String color,
            LocalDate sessionDate,
            String dayOfWeek,
            @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            @JsonFormat(pattern = "HH:mm") LocalTime endTime,
            int durationMinutes,
            SessionType sessionType,
            SessionStatus status,
            boolean generated,
            String notes
    ) {
    }

    public record ExamBrief(
            Long id,
            Long subjectId,
            String subjectName,
            String subjectCode,
            LocalDate examDate,
            @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            @JsonFormat(pattern = "HH:mm") LocalTime endTime,
            Long daysUntilExam,
            double preparationPercent
    ) {
    }

    public record DailyPlanResponse(
            LocalDate date,
            String dayOfWeek,
            long totalPlannedMinutes,
            long completedMinutes,
            double completionPercent,
            int sessionCount,
            List<SessionResponse> sessions,
            List<ExamBrief> examsToday,
            ExamBrief nextExam,
            double dailyTargetHours
    ) {
    }

    public record DaySummary(
            LocalDate date,
            String dayOfWeek,
            long plannedMinutes,
            long completedMinutes,
            int sessionCount
    ) {
    }

    public record WeeklyPlanResponse(
            LocalDate startDate,
            LocalDate endDate,
            long totalPlannedMinutes,
            long completedMinutes,
            double completionPercent,
            List<DaySummary> days
    ) {
    }

    public record PriorityResponse(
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

    public record GenerateResponse(
            String message,
            int sessionsCreated,
            LocalDate fromDate,
            LocalDate toDate,
            List<PriorityResponse> priorities
    ) {
    }

    public record RescheduleRequest(
            @NotNull(message = "New date is required") LocalDate newDate,
            @JsonFormat(pattern = "HH:mm") LocalTime newStartTime
    ) {
    }

    public record PersonalSessionRequest(
            Long subjectId,
            @NotNull(message = "Date is required") LocalDate sessionDate,
            @NotNull(message = "Start time is required") @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            @Min(15) @Max(300) int durationMinutes,
            String notes
    ) {
    }

    public record RebalanceResponse(String message, int sessionsMoved, int stillAtRisk) {
    }
}
