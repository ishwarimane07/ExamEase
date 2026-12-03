package com.examease.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Daily study log. Used by dashboard charts and progress tracking. */
@Entity
@Table(name = "study_progress",
       uniqueConstraints = @UniqueConstraint(name = "uk_progress_user_subject_date",
               columnNames = {"user_id", "subject_id", "progress_date"}),
       indexes = @Index(name = "idx_progress_user_date", columnList = "user_id, progress_date"))
public class StudyProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_progress_user"))
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id",
            foreignKey = @ForeignKey(name = "fk_progress_subject"))
    private Subject subject;

    @Column(name = "progress_date", nullable = false)
    private LocalDate progressDate;

    @Column(name = "hours_studied", nullable = false)
    private double hoursStudied;

    @Column(name = "chapters_completed", nullable = false)
    private int chaptersCompleted;

    @Column(length = 255)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }

    public LocalDate getProgressDate() { return progressDate; }
    public void setProgressDate(LocalDate progressDate) { this.progressDate = progressDate; }

    public double getHoursStudied() { return hoursStudied; }
    public void setHoursStudied(double hoursStudied) { this.hoursStudied = hoursStudied; }

    public int getChaptersCompleted() { return chaptersCompleted; }
    public void setChaptersCompleted(int chaptersCompleted) { this.chaptersCompleted = chaptersCompleted; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
