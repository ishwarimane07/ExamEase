package com.examease.service;

import com.examease.dto.ProgressDtos.NotificationListResponse;
import com.examease.dto.ProgressDtos.NotificationResponse;
import com.examease.entity.*;
import com.examease.exception.ApiException;
import com.examease.repository.*;
import com.examease.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Creates real notifications from the student's data. A dedupe key guarantees
 * the same reminder is never inserted twice for the same day.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ExamRepository examRepository;
    private final StudySessionRepository sessionRepository;
    private final PreferenceService preferenceService;
    private final CurrentUser currentUser;

    public NotificationService(NotificationRepository notificationRepository,
                               ExamRepository examRepository,
                               StudySessionRepository sessionRepository,
                               PreferenceService preferenceService,
                               CurrentUser currentUser) {
        this.notificationRepository = notificationRepository;
        this.examRepository = examRepository;
        this.sessionRepository = sessionRepository;
        this.preferenceService = preferenceService;
        this.currentUser = currentUser;
    }

    @Transactional
    public void sync(User user) {
        StudentPreferences prefs = preferenceService.getOrCreate(user);
        if (!prefs.isNotificationsEnabled()) {
            return;
        }
        LocalDate today = LocalDate.now();

        // 1. Exam reminders for the next 7 days.
        examRepository.findBySubjectUserIdAndExamDateGreaterThanEqualOrderByExamDateAscStartTimeAsc(
                        user.getId(), today)
                .stream()
                .filter(exam -> ChronoUnit.DAYS.between(today, exam.getExamDate()) <= 7)
                .forEach(exam -> {
                    long days = ChronoUnit.DAYS.between(today, exam.getExamDate());
                    String when = days == 0 ? "today" : "in " + days + " day(s)";
                    push(user, NotificationType.EXAM_REMINDER,
                            "Exam " + when + ": " + exam.getSubject().getSubjectName(),
                            "Your " + exam.getSubject().getSubjectName() + " exam is " + when
                                    + " at " + exam.getStartTime() + ". Preparation: "
                                    + String.format("%.0f%%", exam.getSubject().getPreparationPercent()) + ".",
                            "EXAM_" + exam.getId() + "_" + today);
                });

        // 2. Today's study sessions + daily target.
        long sessionsToday = sessionRepository.sessionCount(user.getId(), today);
        if (sessionsToday > 0) {
            push(user, NotificationType.SESSION_REMINDER,
                    "You have " + sessionsToday + " study session(s) today",
                    "Open your daily timetable and start with the first session. Stay consistent!",
                    "SESSION_TODAY_" + today);
        }
        boolean weekend = today.getDayOfWeek().getValue() >= 6;
        double target = weekend ? prefs.getWeekendStudyHours() : prefs.getDailyStudyHours();
        push(user, NotificationType.DAILY_TARGET,
                "Today's target: " + trim(target) + " study hours",
                "Build your day around focused blocks and take the scheduled breaks.",
                "DAILY_TARGET_" + today);

        // 3. Revision reminders.
        examRepository.findBySubjectUserIdAndExamDateGreaterThanEqualOrderByExamDateAscStartTimeAsc(
                        user.getId(), today)
                .stream()
                .filter(exam -> {
                    long days = ChronoUnit.DAYS.between(today, exam.getExamDate());
                    return days >= 0 && days <= prefs.getRevisionDaysBeforeExam();
                })
                .forEach(exam -> push(user, NotificationType.REVISION_REMINDER,
                        "Revision time: " + exam.getSubject().getSubjectName(),
                        "Your exam is on " + exam.getExamDate() + ". Use the revision sessions in your timetable.",
                        "REVISION_" + exam.getSubject().getId() + "_" + today));
    }

    @Transactional
    public void push(User user, NotificationType type, String title, String message, String dedupeKey) {
        if (notificationRepository.existsByUserIdAndDedupeKey(user.getId(), dedupeKey)) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setDedupeKey(dedupeKey);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Transactional
    public NotificationListResponse list() {
        User user = currentUser.get();
        sync(user);
        List<NotificationResponse> items = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toResponse).toList();
        long unread = notificationRepository.countByUserIdAndReadFalse(user.getId());
        return new NotificationListResponse(items, unread);
    }

    @Transactional
    public long unreadCount(User user) {
        return notificationRepository.countByUserIdAndReadFalse(user.getId());
    }

    @Transactional
    public NotificationResponse markRead(Long id) {
        User user = currentUser.get();
        Notification notification = notificationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllRead() {
        return notificationRepository.markAllRead(currentUser.get().getId());
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUser.get();
        Notification notification = notificationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        notificationRepository.delete(notification);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType().name(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }

    private String trim(double value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value);
    }
}
