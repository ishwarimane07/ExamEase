package com.examease.service;

import com.examease.dto.TimetableDtos.*;
import com.examease.entity.*;
import com.examease.exception.ApiException;
import com.examease.repository.*;
import com.examease.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/** Daily / weekly timetable reads plus all study-session actions. */
@Service
public class StudySessionService {

    private final StudySessionRepository sessionRepository;
    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final StudyProgressRepository progressRepository;
    private final PreferenceService preferenceService;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;
    private final DtoMapper mapper;

    public StudySessionService(StudySessionRepository sessionRepository,
                               SubjectRepository subjectRepository,
                               ExamRepository examRepository,
                               StudyProgressRepository progressRepository,
                               PreferenceService preferenceService,
                               NotificationService notificationService,
                               CurrentUser currentUser,
                               DtoMapper mapper) {
        this.sessionRepository = sessionRepository;
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.progressRepository = progressRepository;
        this.preferenceService = preferenceService;
        this.notificationService = notificationService;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    @Transactional
    public DailyPlanResponse daily(LocalDate date) {
        User user = currentUser.get();
        LocalDate day = date != null ? date : LocalDate.now();
        StudentPreferences prefs = preferenceService.getOrCreate(user);

        markStaleAsMissed(user.getId(), LocalDate.now());

        List<StudySession> sessions =
                sessionRepository.findByUserIdAndSessionDateOrderByStartTimeAsc(user.getId(), day);
        long planned = sessionRepository.plannedMinutes(user.getId(), day);
        long completed = sessionRepository.completedMinutes(user.getId(), day);

        List<ExamBrief> examsToday = examRepository.findForUserOnDate(user.getId(), day)
                .stream().map(e -> mapper.toExamBrief(e, LocalDate.now())).toList();

        ExamBrief nextExam = examRepository
                .findBySubjectUserIdAndExamDateGreaterThanEqualOrderByExamDateAscStartTimeAsc(
                        user.getId(), LocalDate.now())
                .stream().findFirst()
                .map(e -> mapper.toExamBrief(e, LocalDate.now()))
                .orElse(null);

        double target = isWeekend(day) ? prefs.getWeekendStudyHours() : prefs.getDailyStudyHours();

        return new DailyPlanResponse(
                day,
                day.getDayOfWeek().name(),
                planned,
                completed,
                percent(completed, planned),
                sessions.size(),
                sessions.stream().map(mapper::toSession).toList(),
                examsToday,
                nextExam,
                target
        );
    }

    @Transactional
    public WeeklyPlanResponse weekly(LocalDate startDate) {
        User user = currentUser.get();
        LocalDate start = startDate != null ? startDate : LocalDate.now().with(DayOfWeek.MONDAY);
        LocalDate end = start.plusDays(6);

        List<StudySession> sessions = sessionRepository
                .findByUserIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
                        user.getId(), start, end);

        Map<LocalDate, List<StudySession>> byDay = sessions.stream()
                .collect(Collectors.groupingBy(StudySession::getSessionDate));

        List<DaySummary> days = new ArrayList<>();
        long totalPlanned = 0;
        long totalCompleted = 0;

        for (int i = 0; i < 7; i++) {
            LocalDate day = start.plusDays(i);
            List<StudySession> daySessions = byDay.getOrDefault(day, List.of());
            long planned = daySessions.stream()
                    .filter(s -> s.getSessionType() != SessionType.BREAK)
                    .mapToLong(StudySession::getDurationMinutes).sum();
            long completed = daySessions.stream()
                    .filter(s -> s.getSessionType() != SessionType.BREAK)
                    .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                    .mapToLong(StudySession::getDurationMinutes).sum();
            totalPlanned += planned;
            totalCompleted += completed;
            days.add(new DaySummary(day, day.getDayOfWeek().name(), planned, completed, daySessions.size()));
        }

        return new WeeklyPlanResponse(start, end, totalPlanned, totalCompleted,
                percent(totalCompleted, totalPlanned), days);
    }

    @Transactional
    public SessionResponse complete(Long id) {
        User user = currentUser.get();
        StudySession session = owned(id, user.getId());

        if (session.getStatus() != SessionStatus.COMPLETED) {
            session.setStatus(SessionStatus.COMPLETED);
            sessionRepository.save(session);
            logProgress(user, session);
        }
        return mapper.toSession(session);
    }

    @Transactional
    public SessionResponse skip(Long id) {
        User user = currentUser.get();
        StudySession session = owned(id, user.getId());
        session.setStatus(SessionStatus.SKIPPED);
        return mapper.toSession(sessionRepository.save(session));
    }

    @Transactional
    public SessionResponse reschedule(Long id, RescheduleRequest request) {
        User user = currentUser.get();
        StudySession session = owned(id, user.getId());
        LocalTime newStart = request.newStartTime() != null
                ? request.newStartTime() : session.getStartTime();
        LocalTime newEnd = newStart.plusMinutes(session.getDurationMinutes());

        if (!newEnd.isAfter(newStart)) {
            throw ApiException.badRequest("Invalid session time");
        }
        if (session.getSubject() != null) {
            Exam exam = examRepository.findBySubjectId(session.getSubject().getId()).orElse(null);
            if (exam != null && !request.newDate().isBefore(exam.getExamDate())) {
                throw ApiException.badRequest(
                        "Sessions for " + session.getSubject().getSubjectName()
                                + " must be before the exam on " + exam.getExamDate());
            }
        }
        assertNoOverlap(user.getId(), request.newDate(), newStart, newEnd, session.getId());

        session.setSessionDate(request.newDate());
        session.setStartTime(newStart);
        session.setEndTime(newEnd);
        session.setStatus(SessionStatus.PLANNED);
        session.setNotes((session.getNotes() == null ? "" : session.getNotes() + " · ")
                + "Rescheduled");
        return mapper.toSession(sessionRepository.save(session));
    }

    @Transactional
    public SessionResponse addPersonal(PersonalSessionRequest request) {
        User user = currentUser.get();
        if (request.durationMinutes() < 15) {
            throw ApiException.badRequest("Session must be at least 15 minutes");
        }
        Subject subject = null;
        if (request.subjectId() != null) {
            subject = subjectRepository.findByIdAndUserId(request.subjectId(), user.getId())
                    .orElseThrow(() -> ApiException.notFound("Subject not found"));
        }
        LocalTime end = request.startTime().plusMinutes(request.durationMinutes());
        assertNoOverlap(user.getId(), request.sessionDate(), request.startTime(), end, null);

        StudySession session = new StudySession();
        session.setUser(user);
        session.setSubject(subject);
        session.setSessionDate(request.sessionDate());
        session.setStartTime(request.startTime());
        session.setEndTime(end);
        session.setDurationMinutes(request.durationMinutes());
        session.setSessionType(SessionType.PERSONAL);
        session.setStatus(SessionStatus.PLANNED);
        session.setGenerated(false);
        session.setNotes(request.notes() == null || request.notes().isBlank()
                ? "Personal study session" : request.notes().trim());
        return mapper.toSession(sessionRepository.save(session));
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUser.get();
        sessionRepository.delete(owned(id, user.getId()));
    }

    /** Moves old planned sessions that were missed to the next free days. */
    @Transactional
    public RebalanceResponse rebalance() {
        User user = currentUser.get();
        LocalDate today = LocalDate.now();
        StudentPreferences prefs = preferenceService.getOrCreate(user);

        List<StudySession> missed = sessionRepository
                .findByUserIdAndStatusAndSessionDateBefore(user.getId(), SessionStatus.PLANNED, today);
        int total = missed.size();

        for (StudySession session : missed) {
            session.setStatus(SessionStatus.MISSED);
        }
        sessionRepository.saveAll(missed);

        int moved = 0;
        int atRisk = 0;

        for (StudySession missedSession : missed) {
            if (missedSession.getSubject() == null) {
                continue;
            }
            Exam exam = examRepository.findBySubjectId(missedSession.getSubject().getId()).orElse(null);
            if (exam == null || !exam.getExamDate().isAfter(today)) {
                atRisk++;
                continue;
            }

            boolean placed = false;
            LocalDate day = today;
            while (day.isBefore(exam.getExamDate())) {
                if (prefs.isIncludeWeekends() || !isWeekend(day)) {
                    LocalTime start = findFreeStart(user.getId(), day,
                            missedSession.getDurationMinutes(), prefs);
                    if (start != null) {
                        StudySession replacement = new StudySession();
                        replacement.setUser(user);
                        replacement.setSubject(missedSession.getSubject());
                        replacement.setSessionDate(day);
                        replacement.setStartTime(start);
                        replacement.setEndTime(start.plusMinutes(missedSession.getDurationMinutes()));
                        replacement.setDurationMinutes(missedSession.getDurationMinutes());
                        replacement.setSessionType(missedSession.getSessionType());
                        replacement.setStatus(SessionStatus.PLANNED);
                        replacement.setGenerated(true);
                        replacement.setNotes("Rescheduled from " + missedSession.getSessionDate());
                        sessionRepository.save(replacement);
                        moved++;
                        placed = true;
                        break;
                    }
                }
                day = day.plusDays(1);
            }
            if (!placed) {
                atRisk++;
            }
        }

        if (total > 0) {
            notificationService.push(user, NotificationType.RECOMMENDATION,
                    "Timetable adjusted",
                    moved + " missed session(s) were rescheduled to the days before your exams"
                            + (atRisk > 0 ? ", but " + atRisk + " could not be moved. Consider increasing daily study hours." : "."),
                    "REBALANCE_" + today);
        }

        String message = total == 0
                ? "No missed sessions found. You are on track!"
                : moved + " of " + total + " missed session(s) rescheduled"
                    + (atRisk > 0 ? ". " + atRisk + " could not fit before the exam." : ".");
        return new RebalanceResponse(message, moved, atRisk);
    }

    private void logProgress(User user, StudySession session) {
        if (session.getSubject() == null) {
            return;
        }
        LocalDate day = session.getSessionDate();
        StudyProgress progress = progressRepository
                .findByUserIdAndSubjectIdAndProgressDate(user.getId(), session.getSubject().getId(), day)
                .orElseGet(() -> {
                    StudyProgress fresh = new StudyProgress();
                    fresh.setUser(user);
                    fresh.setSubject(session.getSubject());
                    fresh.setProgressDate(day);
                    return fresh;
                });
        progress.setHoursStudied(progress.getHoursStudied()
                + session.getDurationMinutes() / 60.0);
        progress.setNotes("Completed study session");
        progressRepository.save(progress);
    }

    private void markStaleAsMissed(Long userId, LocalDate today) {
        List<StudySession> stale = sessionRepository
                .findByUserIdAndStatusAndSessionDateBefore(userId, SessionStatus.PLANNED, today);
        if (!stale.isEmpty()) {
            stale.forEach(s -> s.setStatus(SessionStatus.MISSED));
            sessionRepository.saveAll(stale);
        }
    }

    private void assertNoOverlap(Long userId, LocalDate date, LocalTime start,
                                 LocalTime end, Long excludeId) {
        List<StudySession> sameDay =
                sessionRepository.findByUserIdAndSessionDateOrderByStartTimeAsc(userId, date);
        boolean clash = sameDay.stream()
                .filter(s -> excludeId == null || !Objects.equals(s.getId(), excludeId))
                .anyMatch(s -> start.isBefore(s.getEndTime()) && end.isAfter(s.getStartTime()));
        if (clash) {
            throw ApiException.conflict("This time slot overlaps with an existing session");
        }
    }

    private LocalTime findFreeStart(Long userId, LocalDate date, int minutes,
                                    StudentPreferences prefs) {
        LocalTime candidate = prefs.getPreferredStartTime();
        LocalTime limit = prefs.getPreferredEndTime();
        List<StudySession> sessions =
                sessionRepository.findByUserIdAndSessionDateOrderByStartTimeAsc(userId, date);

        for (int guard = 0; guard < 24; guard++) {
            LocalTime end = candidate.plusMinutes(minutes);
            if (end.isAfter(limit)) {
                return null;
            }
            StudySession clash = null;
            for (StudySession session : sessions) {
                if (candidate.isBefore(session.getEndTime())
                        && end.isAfter(session.getStartTime())) {
                    clash = session;
                    break;
                }
            }
            if (clash == null) {
                return candidate;
            }
            candidate = clash.getEndTime().plusMinutes(prefs.getBreakDurationMinutes());
        }
        return null;
    }

    private StudySession owned(Long id, Long userId) {
        return sessionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Study session not found"));
    }

    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY
                || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private double percent(long completed, long planned) {
        if (planned <= 0) return 0;
        return Math.round(completed * 1000.0 / planned) / 10.0;
    }

    @SuppressWarnings("unused")
    private long minutesBetween(LocalTime a, LocalTime b) {
        return ChronoUnit.MINUTES.between(a, b);
    }
}
