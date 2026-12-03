package com.examease.service;

import com.examease.dto.DashboardDtos.DailyProductivity;
import com.examease.dto.DashboardDtos.SubjectProgressDto;
import com.examease.dto.ProgressDtos.LogProgressRequest;
import com.examease.dto.ProgressDtos.ProgressResponse;
import com.examease.entity.*;
import com.examease.exception.ApiException;
import com.examease.repository.ExamRepository;
import com.examease.repository.StudyProgressRepository;
import com.examease.repository.SubjectRepository;
import com.examease.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProgressService {

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final StudyProgressRepository progressRepository;
    private final DashboardService dashboardService;
    private final CurrentUser currentUser;

    public ProgressService(SubjectRepository subjectRepository,
                           ExamRepository examRepository,
                           StudyProgressRepository progressRepository,
                           DashboardService dashboardService,
                           CurrentUser currentUser) {
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.progressRepository = progressRepository;
        this.dashboardService = dashboardService;
        this.currentUser = currentUser;
    }

    @Transactional
    public ProgressResponse get() {
        User user = currentUser.get();
        LocalDate today = LocalDate.now();

        List<Subject> subjects = subjectRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        List<Exam> exams = examRepository.findBySubjectUserIdOrderByExamDateAscStartTimeAsc(user.getId());
        Map<Long, Exam> examBySubject = exams.stream()
                .collect(Collectors.toMap(e -> e.getSubject().getId(), Function.identity(), (a, b) -> a));

        List<SubjectProgressDto> subjectProgress =
                dashboardService.buildSubjectProgress(user, subjects, examBySubject, today);
        List<DailyProductivity> weekly =
                dashboardService.buildWeekly(user, today.with(DayOfWeek.MONDAY));

        int totalChapters = subjects.stream().mapToInt(Subject::getTotalChapters).sum();
        int completedChapters = subjects.stream().mapToInt(Subject::getCompletedChapters).sum();
        double overall = totalChapters == 0 ? 0
                : Math.round(completedChapters * 10000.0 / totalChapters) / 100.0;

        LocalDate accountStart = user.getCreatedAt() != null
                ? user.getCreatedAt().toLocalDate() : today.minusDays(30);
        double totalHours = progressRepository.sumHours(user.getId(), accountStart, today);
        double weeklyHours = progressRepository.sumHours(user.getId(), today.minusDays(6), today);

        return new ProgressResponse(
                overall,
                totalChapters,
                completedChapters,
                Math.max(totalChapters - completedChapters, 0),
                Math.round(totalHours * 10.0) / 10.0,
                Math.round(weeklyHours * 10.0) / 10.0,
                subjectProgress,
                weekly
        );
    }

    /** Manual study log (useful if the student studies outside the generated plan). */
    @Transactional
    public void log(LogProgressRequest request) {
        User user = currentUser.get();
        if (request.hoursStudied() <= 0) {
            throw ApiException.badRequest("Hours studied must be greater than zero");
        }
        Subject subject = null;
        if (request.subjectId() != null) {
            subject = subjectRepository.findByIdAndUserId(request.subjectId(), user.getId())
                    .orElseThrow(() -> ApiException.notFound("Subject not found"));
        }
        LocalDate date = request.progressDate() != null ? request.progressDate() : LocalDate.now();

        StudyProgress progress;
        if (subject != null) {
            progress = progressRepository
                    .findByUserIdAndSubjectIdAndProgressDate(user.getId(), subject.getId(), date)
                    .orElseGet(StudyProgress::new);
            progress.setSubject(subject);
        } else {
            progress = new StudyProgress();
        }
        progress.setUser(user);
        progress.setProgressDate(date);
        progress.setHoursStudied(progress.getHoursStudied() + request.hoursStudied());
        progress.setChaptersCompleted(progress.getChaptersCompleted() + Math.max(request.chaptersCompleted(), 0));
        progress.setNotes(request.notes());
        progressRepository.save(progress);
    }
}
