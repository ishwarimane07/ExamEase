package com.examease.service;

import com.examease.dto.TimetableDtos.GenerateRequest;
import com.examease.dto.TimetableDtos.GenerateResponse;
import com.examease.dto.TimetableDtos.PriorityResponse;
import com.examease.entity.*;
import com.examease.exception.ApiException;
import com.examease.repository.ExamRepository;
import com.examease.repository.StudySessionRepository;
import com.examease.repository.SubjectRepository;
import com.examease.security.CurrentUser;
import com.examease.service.scheduler.PriorityResult;
import com.examease.service.scheduler.ScheduledSlot;
import com.examease.service.scheduler.StudyScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * TIMETABLE GENERATOR
 * -------------------
 * Loads the student's real data from MySQL, feeds it to StudyScheduler,
 * saves the resulting sessions and returns an explanation of the priorities.
 */
@Service
public class TimetableGenerator {

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final StudySessionRepository sessionRepository;
    private final PreferenceService preferenceService;
    private final StudyScheduler scheduler;
    private final CurrentUser currentUser;

    public TimetableGenerator(SubjectRepository subjectRepository,
                              ExamRepository examRepository,
                              StudySessionRepository sessionRepository,
                              PreferenceService preferenceService,
                              StudyScheduler scheduler,
                              CurrentUser currentUser) {
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.sessionRepository = sessionRepository;
        this.preferenceService = preferenceService;
        this.scheduler = scheduler;
        this.currentUser = currentUser;
    }

    @Transactional
    public GenerateResponse generate(GenerateRequest request) {
        User user = currentUser.get();
        StudentPreferences preferences = preferenceService.getOrCreate(user);
        LocalDate today = LocalDate.now();

        LocalDate from = (request != null && request.fromDate() != null)
                ? request.fromDate() : today;
        if (from.isBefore(today)) {
            from = today;
        }
        boolean includeToday = request == null || request.includeToday() == null || request.includeToday();
        if (!includeToday) {
            from = from.plusDays(1);
        }

        markMissed(user.getId(), today);

        final LocalDate startDate = from;

        List<Subject> subjects = subjectRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        List<Exam> exams = examRepository.findBySubjectUserIdOrderByExamDateAscStartTimeAsc(user.getId());

        // One upcoming exam per subject: the earliest one (list is sorted by date).
        Map<Long, Exam> examBySubject = exams.stream()
                .filter(e -> !e.getExamDate().isBefore(startDate))
                .collect(Collectors.toMap(e -> e.getSubject().getId(), Function.identity(), (a, b) -> a));

        if (examBySubject.isEmpty()) {
            throw ApiException.badRequest(
                    "No upcoming exams found. Add examination dates before generating a timetable.");
        }

        // Keep completed sessions, replace the rest of the future plan.
        sessionRepository.deleteFutureGeneratedPlanned(user.getId(), from);

        List<ScheduledSlot> slots = scheduler.buildPlan(subjects, examBySubject, preferences, from);

        Map<Long, Subject> subjectById = subjects.stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity()));

        List<StudySession> toSave = slots.stream().map(slot -> {
            StudySession session = new StudySession();
            session.setUser(user);
            session.setSubject(subjectById.get(slot.subjectId()));
            session.setSessionDate(slot.date());
            session.setStartTime(slot.startTime());
            session.setEndTime(slot.endTime());
            session.setDurationMinutes(slot.durationMinutes());
            session.setSessionType(slot.type());
            session.setStatus(SessionStatus.PLANNED);
            session.setGenerated(true);
            session.setNotes(slot.notes());
            return session;
        }).toList();

        sessionRepository.saveAll(toSave);

        List<PriorityResponse> priorities = scheduler
                .explain(subjects, examBySubject, preferences, from)
                .stream().map(this::toPriority).toList();

        LocalDate toDate = examBySubject.values().stream()
                .map(Exam::getExamDate)
                .max(Comparator.naturalOrder())
                .orElse(from);

        String message = toSave.isEmpty()
                ? "No study slots could be created. Check your daily study hours and time window."
                : "Timetable generated with " + toSave.size() + " sessions up to "
                    + toDate + ". Breaks and revision sessions included.";

        return new GenerateResponse(message, toSave.size(), from, toDate, priorities);
    }

    /** Marks old planned sessions as MISSED so the dashboard reflects reality. */
    @Transactional
    public int markMissed(Long userId, LocalDate today) {
        List<StudySession> stale = sessionRepository
                .findByUserIdAndStatusAndSessionDateBefore(userId, SessionStatus.PLANNED, today);
        for (StudySession session : stale) {
            session.setStatus(SessionStatus.MISSED);
        }
        sessionRepository.saveAll(stale);
        return stale.size();
    }

    private PriorityResponse toPriority(PriorityResult result) {
        return new PriorityResponse(
                result.subjectId(),
                result.subjectName(),
                result.subjectCode(),
                result.color(),
                result.daysUntilExam(),
                result.score(),
                result.recommendedDailyHours(),
                result.preparationPercent(),
                result.remainingChapters(),
                result.reasons()
        );
    }
}
