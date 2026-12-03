package com.examease.service;

import com.examease.dto.DashboardDtos.DailyProductivity;
import com.examease.dto.DashboardDtos.DashboardResponse;
import com.examease.dto.DashboardDtos.SubjectProgressDto;
import com.examease.dto.ExamDtos.ExamResponse;
import com.examease.dto.TimetableDtos.DailyPlanResponse;
import com.examease.entity.*;
import com.examease.repository.ExamRepository;
import com.examease.repository.StudySessionRepository;
import com.examease.repository.SubjectRepository;
import com.examease.security.CurrentUser;
import com.examease.service.scheduler.PriorityCalculator;
import com.examease.service.scheduler.PriorityResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final StudySessionRepository sessionRepository;
    private final StudySessionService sessionService;
    private final PreferenceService preferenceService;
    private final NotificationService notificationService;
    private final PriorityCalculator priorityCalculator;
    private final CurrentUser currentUser;
    private final DtoMapper mapper;

    public DashboardService(SubjectRepository subjectRepository,
                            ExamRepository examRepository,
                            StudySessionRepository sessionRepository,
                            StudySessionService sessionService,
                            PreferenceService preferenceService,
                            NotificationService notificationService,
                            PriorityCalculator priorityCalculator,
                            CurrentUser currentUser,
                            DtoMapper mapper) {
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.sessionRepository = sessionRepository;
        this.sessionService = sessionService;
        this.preferenceService = preferenceService;
        this.notificationService = notificationService;
        this.priorityCalculator = priorityCalculator;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    @Transactional
    public DashboardResponse build() {
        User user = currentUser.get();
        LocalDate today = LocalDate.now();
        StudentPreferences prefs = preferenceService.getOrCreate(user);
        notificationService.sync(user);

        List<Subject> subjects = subjectRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        List<Exam> exams = examRepository.findBySubjectUserIdOrderByExamDateAscStartTimeAsc(user.getId());
        Map<Long, Exam> examBySubject = exams.stream()
                .collect(Collectors.toMap(e -> e.getSubject().getId(), Function.identity(), (a, b) -> a));

        DailyPlanResponse todayPlan = sessionService.daily(today);

        int totalChapters = subjects.stream().mapToInt(Subject::getTotalChapters).sum();
        int completedChapters = subjects.stream().mapToInt(Subject::getCompletedChapters).sum();
        double overallPreparation = totalChapters == 0 ? 0
                : Math.round(completedChapters * 10000.0 / totalChapters) / 100.0;

        ExamResponse nextExam = exams.stream()
                .filter(e -> !e.getExamDate().isBefore(today))
                .findFirst()
                .map(e -> mapper.toExam(e, today))
                .orElse(null);

        int upcomingExams = (int) exams.stream()
                .filter(e -> !e.getExamDate().isBefore(today))
                .count();

        long totalPlanned = sessionRepository.totalPlannedMinutesAll(user.getId());
        long totalCompleted = sessionRepository.totalCompletedMinutes(user.getId());

        List<SubjectProgressDto> progress = buildSubjectProgress(user, subjects, examBySubject, today);
        List<DailyProductivity> weekly = buildWeekly(user, today.with(DayOfWeek.MONDAY));

        long unread = notificationService.unreadCount(user);

        return new DashboardResponse(
                subjects.size(),
                exams.size(),
                upcomingExams,
                nextExam,
                todayPlan,
                round(todayPlan.totalPlannedMinutes() / 60.0),
                round(todayPlan.completedMinutes() / 60.0),
                round(totalPlanned / 60.0),
                round(totalCompleted / 60.0),
                overallPreparation,
                completedChapters,
                totalChapters,
                (int) unread,
                studyStreak(user, today),
                weekly,
                progress
        );
    }

    public List<SubjectProgressDto> buildSubjectProgress(User user,
                                                         List<Subject> subjects,
                                                         Map<Long, Exam> examBySubject,
                                                         LocalDate today) {
        List<SubjectProgressDto> list = new ArrayList<>();
        for (Subject subject : subjects) {
            long completedMinutes = sessionRepository
                    .completedMinutesForSubject(user.getId(), subject.getId());
            list.add(mapper.toSubjectProgress(subject, examBySubject.get(subject.getId()),
                    completedMinutes / 60.0, today));
        }
        // Nearest exam first, subjects without exam last.
        list.sort(Comparator.comparing(
                SubjectProgressDto::daysUntilExam,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    public List<DailyProductivity> buildWeekly(User user, LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(6);
        List<StudySession> sessions = sessionRepository
                .findByUserIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
                        user.getId(), weekStart, weekEnd);

        Map<LocalDate, List<StudySession>> byDay = sessions.stream()
                .collect(Collectors.groupingBy(StudySession::getSessionDate));

        List<DailyProductivity> result = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = weekStart.plusDays(i);
            List<StudySession> daySessions = byDay.getOrDefault(day, List.of()).stream()
                    .filter(s -> s.getSessionType() != SessionType.BREAK)
                    .toList();
            double planned = daySessions.stream()
                    .mapToLong(StudySession::getDurationMinutes).sum() / 60.0;
            double completed = daySessions.stream()
                    .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                    .mapToLong(StudySession::getDurationMinutes).sum() / 60.0;
            result.add(new DailyProductivity(
                    day,
                    day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    round(planned),
                    round(completed)
            ));
        }
        return result;
    }

    /** Priorities for today, reused by the recommendations page. */
    public List<PriorityResult> todayPriorities(User user) {
        List<Subject> subjects = subjectRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        List<Exam> exams = examRepository.findBySubjectUserIdOrderByExamDateAscStartTimeAsc(
                user.getId());
        Map<Long, Exam> examBySubject = exams.stream()
                .filter(e -> !e.getExamDate().isBefore(LocalDate.now()))
                .collect(Collectors.toMap(e -> e.getSubject().getId(), Function.identity(), (a, b) -> a));
        StudentPreferences prefs = preferenceService.getOrCreate(user);
        List<PriorityResult> result = new ArrayList<>();
        Exam next = exams.stream()
                .filter(e -> !e.getExamDate().isBefore(LocalDate.now()))
                .findFirst().orElse(null);

        for (Subject subject : subjects) {
            Exam exam = examBySubject.get(subject.getId());
            if (exam == null) continue;
            boolean isNext = next != null && next.getSubject().getId().equals(subject.getId());
            result.add(priorityCalculator.calculate(subject, exam, LocalDate.now(),
                    prefs, 1, isNext));
        }
        result.sort(Comparator.comparingDouble(PriorityResult::score).reversed());
        return result;
    }

    private int studyStreak(User user, LocalDate today) {
        List<StudySession> completed = sessionRepository
                .findByUserIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
                        user.getId(), today.minusDays(90), today)
                .stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .toList();
        Set<LocalDate> days = completed.stream()
                .map(StudySession::getSessionDate)
                .collect(Collectors.toSet());
        if (days.isEmpty()) return 0;

        LocalDate cursor = days.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
