package com.examease.service;

import com.examease.dto.ProgressDtos.RecommendationResponse;
import com.examease.entity.*;
import com.examease.repository.ExamRepository;
import com.examease.repository.StudySessionRepository;
import com.examease.repository.SubjectRepository;
import com.examease.security.CurrentUser;
import com.examease.service.scheduler.PriorityResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Rule-based recommendations produced from the student's live MySQL data. */
@Service
public class RecommendationService {

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final StudySessionRepository sessionRepository;
    private final DashboardService dashboardService;
    private final CurrentUser currentUser;

    public RecommendationService(SubjectRepository subjectRepository,
                                 ExamRepository examRepository,
                                 StudySessionRepository sessionRepository,
                                 DashboardService dashboardService,
                                 CurrentUser currentUser) {
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.sessionRepository = sessionRepository;
        this.dashboardService = dashboardService;
        this.currentUser = currentUser;
    }

    @Transactional
    public List<RecommendationResponse> get() {
        User user = currentUser.get();
        LocalDate today = LocalDate.now();
        List<Subject> subjects = subjectRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        List<Exam> exams = examRepository
                .findBySubjectUserIdAndExamDateGreaterThanEqualOrderByExamDateAscStartTimeAsc(
                        user.getId(), today);

        List<RecommendationResponse> recommendations = new ArrayList<>();

        if (subjects.isEmpty()) {
            recommendations.add(new RecommendationResponse(
                    "SETUP", "Start by adding your subjects",
                    "Add each subject with its syllabus details so ExamEase can build your preparation plan.",
                    "warning", "book-open", "Add subject", "/subjects"));
            return recommendations;
        }

        if (exams.isEmpty()) {
            recommendations.add(new RecommendationResponse(
                    "SETUP", "Add your examination schedule",
                    "No upcoming exams found. Add exam dates and the timetable generator will create a study plan.",
                    "warning", "calendar-plus", "Add exam", "/exams"));
        }

        Exam next = exams.isEmpty() ? null : exams.get(0);
        if (next != null) {
            long days = ChronoUnit.DAYS.between(today, next.getExamDate());
            String subjectName = next.getSubject().getSubjectName();
            double prep = next.getSubject().getPreparationPercent();

            if (days == 0) {
                recommendations.add(new RecommendationResponse(
                        "EXAM", "Exam today: " + subjectName,
                        "Your " + subjectName + " exam starts at " + next.getStartTime()
                                + ". Do a light revision and stay calm.",
                        "critical", "alarm-clock", "Open timetable", "/timetable/daily"));
            } else if (days <= 3) {
                recommendations.add(new RecommendationResponse(
                        "EXAM", "Your next examination is approaching",
                        "You have " + days + " day(s) remaining for " + subjectName
                                + " (exam on " + next.getExamDate() + "). Follow the revision sessions in your plan.",
                        "critical", "alarm-clock", "Open timetable", "/timetable/daily"));
            } else if (days <= 7) {
                recommendations.add(new RecommendationResponse(
                        "EXAM", "Upcoming exam in " + days + " days",
                        subjectName + " is your next paper on " + next.getExamDate()
                                + ". Keep at least one focused session every day.",
                        "warning", "calendar-clock", "View exams", "/exams"));
            }

            if (prep < 50) {
                recommendations.add(new RecommendationResponse(
                        "PREPARATION", "Only " + Math.round(prep) + "% of " + subjectName + " is prepared",
                        "With " + days + " day(s) left, prioritise the remaining "
                                + next.getSubject().getRemainingChapters() + " chapter(s).",
                        "high", "target", "Update progress", "/progress"));
            } else if (prep >= 75) {
                recommendations.add(new RecommendationResponse(
                        "PREPARATION", "Your " + subjectName + " syllabus is " + Math.round(prep) + "% complete",
                        "Strong progress. Use the remaining days for practice papers and revision.",
                        "info", "check-circle", "View progress", "/progress"));
            }
        }

        // Missed sessions that still need to be rearranged.
        List<StudySession> missed = sessionRepository
                .findByUserIdAndStatusAndSessionDateBefore(user.getId(), SessionStatus.PLANNED, today);
        if (!missed.isEmpty()) {
            recommendations.add(new RecommendationResponse(
                    "DISCIPLINE", "You missed " + missed.size() + " study session(s)",
                    "ExamEase can move those sessions to the free days before your exams.",
                    "high", "rotate-ccw", "Rebalance timetable", "/timetable/daily"));
        }

        // Study hours vs target this week.
        LocalDate monday = today.with(java.time.DayOfWeek.MONDAY);
        List<StudySession> thisWeek = sessionRepository
                .findByUserIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
                        user.getId(), monday, monday.plusDays(6));
        long plannedMinutes = thisWeek.stream()
                .filter(s -> s.getSessionType() != SessionType.BREAK)
                .mapToLong(StudySession::getDurationMinutes).sum();
        long completedMinutes = thisWeek.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .mapToLong(StudySession::getDurationMinutes).sum();
        if (plannedMinutes > 0 && completedMinutes * 100.0 / plannedMinutes < 50) {
            recommendations.add(new RecommendationResponse(
                    "PRODUCTIVITY", "This week is below target",
                    "You completed " + Math.round(completedMinutes / 60.0) + "h of "
                            + Math.round(plannedMinutes / 60.0)
                            + "h planned. Complete one extra session today to recover.",
                    "warning", "trending-up", "Daily timetable", "/timetable/daily"));
        }

        // Lowest preparation subject with an upcoming exam.
        subjects.stream()
                .filter(s -> s.getPreparationPercent() < 60)
                .min(Comparator.comparingDouble(Subject::getPreparationPercent))
                .ifPresent(weak -> recommendations.add(new RecommendationResponse(
                        "PREPARATION", weak.getSubjectName() + " needs attention",
                        "You have completed " + weak.getCompletedChapters() + " of "
                                + weak.getTotalChapters() + " chapters ("
                                + Math.round(weak.getPreparationPercent()) + "%). "
                                + weak.getRemainingChapters() + " chapter(s) remain.",
                        "high", "alert-triangle", "Open subject", "/progress")));

        // Revision reminder for every subject in its revision window.
        for (Exam exam : exams) {
            long days = ChronoUnit.DAYS.between(today, exam.getExamDate());
            if (days >= 1 && days <= 2) {
                recommendations.add(new RecommendationResponse(
                        "REVISION", "Revision window: " + exam.getSubject().getSubjectName(),
                        "Your exam is in " + days + " day(s). Revise formulas, summaries and previous mistakes.",
                        "warning", "book-marked", "Open weekly plan", "/timetable/weekly"));
            }
        }

        // Top priority explanation from the real algorithm.
        List<PriorityResult> priorities = dashboardService.todayPriorities(user);
        if (!priorities.isEmpty()) {
            PriorityResult top = priorities.get(0);
            recommendations.add(new RecommendationResponse(
                    "PRIORITY", "Study " + top.subjectName() + " first today",
                    "Why: " + String.join(", ", top.reasons())
                            + ". Suggested " + top.recommendedDailyHours() + " hour(s) today.",
                    "info", "sparkles", "Generate plan", "/timetable/generate"));
        }

        // Today's session overview.
        long todayCount = sessionRepository.sessionCount(user.getId(), today);
        if (todayCount > 0) {
            recommendations.add(new RecommendationResponse(
                    "TODAY", todayCount + " session(s) scheduled today",
                    "Small consistent blocks beat last-minute cramming. Tick sessions when you finish them.",
                    "info", "list-checks", "Today's schedule", "/timetable/daily"));
        }

        // Sort by severity and keep the list readable.
        List<String> order = List.of("critical", "high", "warning", "info");
        recommendations.sort(Comparator.comparingInt(
                r -> order.indexOf(r.severity().toLowerCase(Locale.ROOT))));
        return recommendations.stream().limit(8).toList();
    }
}
