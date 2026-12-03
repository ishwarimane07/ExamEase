package com.examease.service;

import com.examease.dto.DashboardDtos.SubjectProgressDto;
import com.examease.dto.ExamDtos.ExamResponse;
import com.examease.dto.SubjectDtos.SubjectResponse;
import com.examease.dto.TimetableDtos.ExamBrief;
import com.examease.dto.TimetableDtos.SessionResponse;
import com.examease.entity.Exam;
import com.examease.entity.Subject;
import com.examease.entity.StudySession;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Single place that converts entities into API responses. */
@Component
public class DtoMapper {

    public String colorFor(Subject subject) {
        return ColorPalette.forId(subject.getId());
    }

    public long daysUntil(LocalDate examDate, LocalDate today) {
        return ChronoUnit.DAYS.between(today, examDate);
    }

    public SubjectResponse toSubject(Subject subject, Exam exam, LocalDate today) {
        return new SubjectResponse(
                subject.getId(),
                subject.getSubjectName(),
                subject.getSubjectCode(),
                subject.getImportance(),
                subject.getDifficulty(),
                subject.getTotalChapters(),
                subject.getCompletedChapters(),
                subject.getRemainingChapters(),
                subject.getPreparationPercent(),
                subject.getConfidenceLevel(),
                subject.getExpectedStudyHours(),
                exam != null ? exam.getExamDate() : null,
                exam != null ? exam.getStartTime() : null,
                exam != null ? exam.getEndTime() : null,
                exam != null ? exam.getVenue() : null,
                exam != null ? daysUntil(exam.getExamDate(), today) : null,
                colorFor(subject)
        );
    }

    public ExamResponse toExam(Exam exam, LocalDate today) {
        Subject subject = exam.getSubject();
        return new ExamResponse(
                exam.getId(),
                subject.getId(),
                subject.getSubjectName(),
                subject.getSubjectCode(),
                exam.getExamDate(),
                exam.getStartTime(),
                exam.getEndTime(),
                exam.getVenue(),
                exam.getNotes(),
                daysUntil(exam.getExamDate(), today),
                subject.getPreparationPercent(),
                colorFor(subject)
        );
    }

    public ExamBrief toExamBrief(Exam exam, LocalDate today) {
        Subject subject = exam.getSubject();
        return new ExamBrief(
                exam.getId(),
                subject.getId(),
                subject.getSubjectName(),
                subject.getSubjectCode(),
                exam.getExamDate(),
                exam.getStartTime(),
                exam.getEndTime(),
                daysUntil(exam.getExamDate(), today),
                subject.getPreparationPercent()
        );
    }

    public SessionResponse toSession(StudySession session) {
        Subject subject = session.getSubject();
        return new SessionResponse(
                session.getId(),
                subject != null ? subject.getId() : null,
                subject != null ? subject.getSubjectName() : "Personal",
                subject != null ? subject.getSubjectCode() : "PERSONAL",
                subject != null ? colorFor(subject) : "#94a3b8",
                session.getSessionDate(),
                session.getSessionDate().getDayOfWeek().name(),
                session.getStartTime(),
                session.getEndTime(),
                session.getDurationMinutes(),
                session.getSessionType(),
                session.getStatus(),
                session.isGenerated(),
                session.getNotes()
        );
    }

    public SubjectProgressDto toSubjectProgress(Subject subject, Exam exam,
                                                double studyHours, LocalDate today) {
        Long daysUntil = exam != null ? daysUntil(exam.getExamDate(), today) : null;
        return new SubjectProgressDto(
                subject.getId(),
                subject.getSubjectName(),
                subject.getSubjectCode(),
                colorFor(subject),
                subject.getTotalChapters(),
                subject.getCompletedChapters(),
                subject.getRemainingChapters(),
                subject.getPreparationPercent(),
                subject.getConfidenceLevel(),
                subject.getImportance(),
                subject.getDifficulty(),
                Math.round(studyHours * 10.0) / 10.0,
                exam != null ? exam.getExamDate() : null,
                daysUntil,
                revisionStatus(subject, daysUntil)
        );
    }

    private String revisionStatus(Subject subject, Long daysUntil) {
        if (daysUntil == null) return "No exam scheduled";
        if (daysUntil < 0) return "Exam completed";
        if (daysUntil == 0) return "Exam today";
        if (daysUntil <= 2) return "Final revision";
        if (daysUntil <= 5) return "Revision window";
        if (subject.getPreparationPercent() >= 75) return "Well prepared";
        return "In progress";
    }
}
