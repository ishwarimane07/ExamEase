package com.examease.dto;

import java.time.LocalDate;
import java.util.List;

public final class ProgressDtos {

    private ProgressDtos() {
    }

    public record ProgressResponse(
            double overallPreparation,
            int totalChapters,
            int completedChapters,
            int remainingChapters,
            double totalStudyHours,
            double weeklyStudyHours,
            List<DashboardDtos.SubjectProgressDto> subjects,
            List<DashboardDtos.DailyProductivity> weekly
    ) {
    }

    public record LogProgressRequest(
            Long subjectId,
            LocalDate progressDate,
            double hoursStudied,
            int chaptersCompleted,
            String notes
    ) {
    }

    public record RecommendationResponse(
            String type,
            String title,
            String message,
            String severity,
            String icon,
            String actionLabel,
            String actionPath
    ) {
    }

    public record NotificationResponse(
            Long id,
            String title,
            String message,
            String type,
            boolean isRead,
            java.time.LocalDateTime createdAt
    ) {
    }

    public record NotificationListResponse(List<NotificationResponse> items, long unreadCount) {
    }
}
