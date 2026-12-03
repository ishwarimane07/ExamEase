package com.examease.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * A subject in the student's syllabus together with preparation details.
 * The preparation percentage and remaining chapters are derived here
 * (encapsulation + single source of truth).
 */
@Entity
@Table(name = "subjects",
       uniqueConstraints = @UniqueConstraint(name = "uk_subject_user_code",
               columnNames = {"user_id", "subject_code"}))
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_subject_user"))
    private User user;

    @Column(name = "subject_name", nullable = false, length = 120)
    private String subjectName;

    @Column(name = "subject_code", nullable = false, length = 30)
    private String subjectCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Importance importance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty;

    @Column(name = "total_chapters", nullable = false)
    private int totalChapters;

    @Column(name = "completed_chapters", nullable = false)
    private int completedChapters;

    /** 1 (not confident) .. 5 (very confident). */
    @Column(name = "confidence_level", nullable = false)
    private int confidenceLevel;

    @Column(name = "expected_study_hours", nullable = false)
    private double expectedStudyHours;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        if (this.completedChapters < 0) this.completedChapters = 0;
        if (this.completedChapters > this.totalChapters) this.completedChapters = this.totalChapters;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        if (this.completedChapters < 0) this.completedChapters = 0;
        if (this.completedChapters > this.totalChapters) this.completedChapters = this.totalChapters;
    }

    /** 0..100 preparation level. */
    @Transient
    public double getPreparationPercent() {
        if (totalChapters <= 0) return 0;
        return Math.round((completedChapters * 10000.0 / totalChapters)) / 100.0;
    }

    @Transient
    public int getRemainingChapters() {
        return Math.max(totalChapters - completedChapters, 0);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

    public String getSubjectCode() { return subjectCode; }
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }

    public Importance getImportance() { return importance; }
    public void setImportance(Importance importance) { this.importance = importance; }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public int getTotalChapters() { return totalChapters; }
    public void setTotalChapters(int totalChapters) { this.totalChapters = totalChapters; }

    public int getCompletedChapters() { return completedChapters; }
    public void setCompletedChapters(int completedChapters) { this.completedChapters = completedChapters; }

    public int getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(int confidenceLevel) { this.confidenceLevel = confidenceLevel; }

    public double getExpectedStudyHours() { return expectedStudyHours; }
    public void setExpectedStudyHours(double expectedStudyHours) { this.expectedStudyHours = expectedStudyHours; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
