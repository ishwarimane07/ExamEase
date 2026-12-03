package com.examease.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ChapterDtos {

    private ChapterDtos() {
    }

    public record ChapterRequest(
            @Min(value = 1, message = "Chapter number must be at least 1") int chapterNumber,
            @NotBlank(message = "Chapter title is required") @Size(max = 150) String title,
            boolean completed
    ) {
    }

    public record ChapterResponse(
            Long id,
            Long subjectId,
            int chapterNumber,
            String title,
            boolean completed,
            LocalDateTime completedAt
    ) {
    }
}
