package com.examease.dto;

import com.examease.entity.Difficulty;
import com.examease.entity.Importance;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public final class SubjectDtos {

    private SubjectDtos() {
    }

    public record SubjectRequest(
            @NotBlank(message = "Subject name is required") @Size(max = 120) String subjectName,
            @NotBlank(message = "Subject code is required") @Size(max = 30) String subjectCode,
            @NotNull(message = "Importance is required") Importance importance,
            @NotNull(message = "Difficulty is required") Difficulty difficulty,
            @Min(value = 1, message = "Total chapters must be at least 1") @Max(200) int totalChapters,
            @Min(value = 0, message = "Completed chapters cannot be negative") int completedChapters,
            @Min(1) @Max(5) int confidenceLevel,
            @Min(0) double expectedStudyHours
    ) {
    }

    public record ProgressUpdateRequest(
            @Min(value = 0, message = "Completed chapters cannot be negative") int completedChapters,
            @Min(1) @Max(5) int confidenceLevel
    ) {
    }

    public record SubjectResponse(
            Long id,
            String subjectName,
            String subjectCode,
            Importance importance,
            Difficulty difficulty,
            int totalChapters,
            int completedChapters,
            int remainingChapters,
            double preparationPercent,
            int confidenceLevel,
            double expectedStudyHours,
            LocalDate examDate,
            @JsonFormat(pattern = "HH:mm") LocalTime examStartTime,
            @JsonFormat(pattern = "HH:mm") LocalTime examEndTime,
            String venue,
            Long daysUntilExam,
            String color
    ) {
    }
}
