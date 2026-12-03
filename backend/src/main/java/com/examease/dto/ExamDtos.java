package com.examease.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public final class ExamDtos {

    private ExamDtos() {
    }

    public record ExamRequest(
            @NotNull(message = "Select a subject") Long subjectId,
            @NotNull(message = "Exam date is required") LocalDate examDate,
            @NotNull(message = "Start time is required") @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            @NotNull(message = "End time is required") @JsonFormat(pattern = "HH:mm") LocalTime endTime,
            String venue,
            String notes
    ) {
    }

    public record ExamResponse(
            Long id,
            Long subjectId,
            String subjectName,
            String subjectCode,
            LocalDate examDate,
            @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            @JsonFormat(pattern = "HH:mm") LocalTime endTime,
            String venue,
            String notes,
            Long daysUntilExam,
            double preparationPercent,
            String color
    ) {
    }
}
