package com.examease.entity;

import jakarta.persistence.*;
import java.time.LocalTime;

/** Study preferences used by the timetable algorithm. */
@Entity
@Table(name = "student_preferences",
       uniqueConstraints = @UniqueConstraint(name = "uk_pref_user", columnNames = "user_id"))
public class StudentPreferences {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pref_user"))
    private User user;

    @Column(name = "daily_study_hours", nullable = false)
    private double dailyStudyHours = 5.0;

    @Column(name = "weekend_study_hours", nullable = false)
    private double weekendStudyHours = 6.0;

    @Column(name = "preferred_start_time", nullable = false)
    private LocalTime preferredStartTime = LocalTime.of(8, 0);

    @Column(name = "preferred_end_time", nullable = false)
    private LocalTime preferredEndTime = LocalTime.of(22, 0);

    @Column(name = "session_length_minutes", nullable = false)
    private int sessionLengthMinutes = 60;

    @Column(name = "break_duration_minutes", nullable = false)
    private int breakDurationMinutes = 15;

    @Column(name = "revision_days_before_exam", nullable = false)
    private int revisionDaysBeforeExam = 2;

    @Column(name = "include_weekends", nullable = false)
    private boolean includeWeekends = true;

    @Column(name = "reminder_minutes_before", nullable = false)
    private int reminderMinutesBefore = 30;

    @Column(name = "notifications_enabled", nullable = false)
    private boolean notificationsEnabled = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_study_period", nullable = false, length = 20)
    private StudyPeriod preferredStudyPeriod = StudyPeriod.MORNING;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public double getDailyStudyHours() { return dailyStudyHours; }
    public void setDailyStudyHours(double dailyStudyHours) { this.dailyStudyHours = dailyStudyHours; }

    public double getWeekendStudyHours() { return weekendStudyHours; }
    public void setWeekendStudyHours(double weekendStudyHours) { this.weekendStudyHours = weekendStudyHours; }

    public LocalTime getPreferredStartTime() { return preferredStartTime; }
    public void setPreferredStartTime(LocalTime preferredStartTime) { this.preferredStartTime = preferredStartTime; }

    public LocalTime getPreferredEndTime() { return preferredEndTime; }
    public void setPreferredEndTime(LocalTime preferredEndTime) { this.preferredEndTime = preferredEndTime; }

    public int getSessionLengthMinutes() { return sessionLengthMinutes; }
    public void setSessionLengthMinutes(int sessionLengthMinutes) { this.sessionLengthMinutes = sessionLengthMinutes; }

    public int getBreakDurationMinutes() { return breakDurationMinutes; }
    public void setBreakDurationMinutes(int breakDurationMinutes) { this.breakDurationMinutes = breakDurationMinutes; }

    public int getRevisionDaysBeforeExam() { return revisionDaysBeforeExam; }
    public void setRevisionDaysBeforeExam(int revisionDaysBeforeExam) { this.revisionDaysBeforeExam = revisionDaysBeforeExam; }

    public boolean isIncludeWeekends() { return includeWeekends; }
    public void setIncludeWeekends(boolean includeWeekends) { this.includeWeekends = includeWeekends; }

    public int getReminderMinutesBefore() { return reminderMinutesBefore; }
    public void setReminderMinutesBefore(int reminderMinutesBefore) { this.reminderMinutesBefore = reminderMinutesBefore; }

    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }

    public StudyPeriod getPreferredStudyPeriod() { return preferredStudyPeriod; }
    public void setPreferredStudyPeriod(StudyPeriod preferredStudyPeriod) { this.preferredStudyPeriod = preferredStudyPeriod; }
}
