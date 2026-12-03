package com.examease.dto;

import com.examease.entity.Difficulty;
import com.examease.entity.Importance;

import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record SubjectProgressDto(
            Long subjectId,
            String subjectName,
            String subjectCode,
            String color,
            int totalChapters,
            int completedChapters,
            int remainingChapters,
            double preparationPercent,
            int confidenceLevel,
            Importance importance,
            Difficulty difficulty,
            double studyHours,
            LocalDate examDate,
            Long daysUntilExam,
            String revisionStatus
    ) {
    }

    public record DailyProductivity(
            LocalDate date,
            String day,
            double plannedHours,
            double completedHours
    ) {
    }

    public record DashboardResponse(
            int totalSubjects,
            int totalExams,
            int upcomingExams,
            ExamDtos.ExamResponse nextExam,
            TimetableDtos.DailyPlanResponse todayPlan,
            double plannedHoursToday,
            double completedHoursToday,
            double totalPlannedHours,
            double totalCompletedHours,
            double overallPreparation,
            int completedChapters,
            int totalChapters,
            int unreadNotifications,
            int studyStreak,
            List<DailyProductivity> weeklyProductivity,
            List<SubjectProgressDto> subjectProgress
    ) {
    }
}
