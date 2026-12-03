package com.examease.service;

import com.examease.dto.SubjectDtos.SubjectRequest;
import com.examease.dto.SubjectDtos.SubjectResponse;
import com.examease.entity.Chapter;
import com.examease.entity.Exam;
import com.examease.entity.Subject;
import com.examease.entity.User;
import com.examease.exception.ApiException;
import com.examease.repository.*;
import com.examease.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final ChapterRepository chapterRepository;
    private final StudySessionRepository sessionRepository;
    private final StudyProgressRepository progressRepository;
    private final CurrentUser currentUser;
    private final DtoMapper mapper;

    public SubjectService(SubjectRepository subjectRepository,
                          ExamRepository examRepository,
                          ChapterRepository chapterRepository,
                          StudySessionRepository sessionRepository,
                          StudyProgressRepository progressRepository,
                          CurrentUser currentUser,
                          DtoMapper mapper) {
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.chapterRepository = chapterRepository;
        this.sessionRepository = sessionRepository;
        this.progressRepository = progressRepository;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> list() {
        User user = currentUser.get();
        LocalDate today = LocalDate.now();
        List<Subject> subjects = subjectRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        Map<Long, Exam> exams = examRepository.findBySubjectUserIdOrderByExamDateAscStartTimeAsc(user.getId())
                .stream().collect(Collectors.toMap(e -> e.getSubject().getId(), Function.identity()));
        return subjects.stream()
                .map(s -> mapper.toSubject(s, exams.get(s.getId()), today))
                .toList();
    }

    @Transactional(readOnly = true)
    public SubjectResponse get(Long id) {
        User user = currentUser.get();
        Subject subject = owned(id, user.getId());
        Exam exam = examRepository.findBySubjectId(subject.getId()).orElse(null);
        return mapper.toSubject(subject, exam, LocalDate.now());
    }

    @Transactional
    public SubjectResponse create(SubjectRequest request) {
        User user = currentUser.get();
        validate(request);

        if (subjectRepository.existsByUserIdAndSubjectCodeIgnoreCase(
                user.getId(), request.subjectCode())) {
            throw ApiException.conflict("You already have a subject with code " + request.subjectCode());
        }

        Subject subject = new Subject();
        subject.setUser(user);
        apply(subject, request);
        subject = subjectRepository.save(subject);

        // Create the chapter checklist so the student can tick chapters immediately.
        createChapterRows(subject, request.totalChapters(), request.completedChapters());

        Exam exam = examRepository.findBySubjectId(subject.getId()).orElse(null);
        return mapper.toSubject(subject, exam, LocalDate.now());
    }

    @Transactional
    public SubjectResponse update(Long id, SubjectRequest request) {
        User user = currentUser.get();
        validate(request);
        Subject subject = owned(id, user.getId());

        if (subjectRepository.existsByUserIdAndSubjectCodeIgnoreCaseAndIdNot(
                user.getId(), request.subjectCode(), id)) {
            throw ApiException.conflict("You already have a subject with code " + request.subjectCode());
        }

        apply(subject, request);
        syncChapterRows(subject, request.totalChapters(), request.completedChapters());

        subject = subjectRepository.save(subject);
        Exam exam = examRepository.findBySubjectId(subject.getId()).orElse(null);
        return mapper.toSubject(subject, exam, LocalDate.now());
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUser.get();
        Subject subject = owned(id, user.getId());

        // Explicit deletes keep the database consistent and are easy to explain in a viva.
        sessionRepository.deleteBySubjectId(subject.getId());
        progressRepository.deleteBySubjectId(subject.getId());
        chapterRepository.deleteBySubjectId(subject.getId());
        examRepository.deleteBySubjectId(subject.getId());
        subjectRepository.delete(subject);
    }

    /**
     * Updates chapter completion from a quick action (e.g. "mark next chapter done").
     */
    @Transactional
    public SubjectResponse updateProgress(Long id, int completedChapters, int confidenceLevel) {
        User user = currentUser.get();
        Subject subject = owned(id, user.getId());

        int total = subject.getTotalChapters();
        if (completedChapters < 0 || completedChapters > total) {
            throw ApiException.badRequest(
                    "Completed chapters must be between 0 and " + total);
        }
        if (confidenceLevel < 1 || confidenceLevel > 5) {
            throw ApiException.badRequest("Confidence level must be between 1 and 5");
        }

        List<Chapter> chapters = chapterRepository.findBySubjectIdOrderByChapterNumberAsc(subject.getId());
        if (chapters.isEmpty() && total > 0) {
            createChapterRows(subject, total, completedChapters);
        } else {
            // mark/unmark rows so the checklist matches the requested number
            int marked = 0;
            for (Chapter chapter : chapters) {
                boolean shouldBeDone = chapter.getChapterNumber() <= completedChapters;
                if (shouldBeDone != chapter.isCompleted()) {
                    chapter.setCompleted(shouldBeDone);
                    chapter.setCompletedAt(shouldBeDone ? LocalDateTime.now() : null);
                    chapterRepository.save(chapter);
                }
                if (chapter.isCompleted()) marked++;
            }
            subject.setCompletedChapters(marked);
            subject.setTotalChapters(chapters.size());
        }

        subject.setConfidenceLevel(confidenceLevel);
        subject = subjectRepository.save(subject);
        Exam exam = examRepository.findBySubjectId(subject.getId()).orElse(null);
        return mapper.toSubject(subject, exam, LocalDate.now());
    }

    @Transactional
    public void syncFromChapters(Subject subject) {
        long total = chapterRepository.countBySubjectId(subject.getId());
        long completed = chapterRepository.countBySubjectIdAndCompletedTrue(subject.getId());
        subject.setTotalChapters((int) total);
        subject.setCompletedChapters((int) completed);
        subjectRepository.save(subject);
    }

    public Subject owned(Long id, Long userId) {
        return subjectRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
    }

    private void apply(Subject subject, SubjectRequest request) {
        subject.setSubjectName(request.subjectName().trim());
        subject.setSubjectCode(request.subjectCode().trim().toUpperCase());
        subject.setImportance(request.importance());
        subject.setDifficulty(request.difficulty());
        subject.setTotalChapters(request.totalChapters());
        subject.setCompletedChapters(Math.min(request.completedChapters(), request.totalChapters()));
        subject.setConfidenceLevel(request.confidenceLevel());
        subject.setExpectedStudyHours(request.expectedStudyHours());
    }

    private void validate(SubjectRequest request) {
        if (request.completedChapters() > request.totalChapters()) {
            throw ApiException.badRequest("Completed chapters cannot exceed total chapters");
        }
    }

    private void createChapterRows(Subject subject, int total, int completed) {
        for (int i = 1; i <= total; i++) {
            Chapter chapter = new Chapter();
            chapter.setSubject(subject);
            chapter.setChapterNumber(i);
            chapter.setTitle("Chapter " + i);
            boolean done = i <= completed;
            chapter.setCompleted(done);
            chapter.setCompletedAt(done ? LocalDateTime.now() : null);
            chapterRepository.save(chapter);
        }
    }

    private void syncChapterRows(Subject subject, int newTotal, int requestedCompleted) {
        List<Chapter> chapters = chapterRepository.findBySubjectIdOrderByChapterNumberAsc(subject.getId());

        if (newTotal < chapters.size()) {
            // Remove only uncompleted chapters from the tail.
            List<Chapter> removable = chapters.stream()
                    .filter(c -> c.getChapterNumber() > newTotal)
                    .sorted((a, b) -> Integer.compare(b.getChapterNumber(), a.getChapterNumber()))
                    .toList();
            for (Chapter chapter : removable) {
                if (chapter.isCompleted()) {
                    throw ApiException.badRequest(
                            "Chapter " + chapter.getChapterNumber()
                                    + " is completed. Unmark it before reducing the total chapters.");
                }
                chapterRepository.delete(chapter);
            }
            chapters = chapterRepository.findBySubjectIdOrderByChapterNumberAsc(subject.getId());
        }

        int next = chapters.size() + 1;
        for (int i = next; i <= newTotal; i++) {
            Chapter chapter = new Chapter();
            chapter.setSubject(subject);
            chapter.setChapterNumber(i);
            chapter.setTitle("Chapter " + i);
            chapter.setCompleted(false);
            chapterRepository.save(chapter);
        }

        chapters = chapterRepository.findBySubjectIdOrderByChapterNumberAsc(subject.getId());
        int target = Math.min(requestedCompleted, newTotal);
        int currentlyDone = (int) chapters.stream().filter(Chapter::isCompleted).count();

        if (target > currentlyDone) {
            for (Chapter chapter : chapters) {
                if (target <= currentlyDone) break;
                if (!chapter.isCompleted()) {
                    chapter.setCompleted(true);
                    chapter.setCompletedAt(LocalDateTime.now());
                    chapterRepository.save(chapter);
                    currentlyDone++;
                }
            }
        } else if (target < currentlyDone) {
            List<Chapter> done = chapters.stream()
                    .filter(Chapter::isCompleted)
                    .sorted((a, b) -> Integer.compare(b.getChapterNumber(), a.getChapterNumber()))
                    .toList();
            for (Chapter chapter : done) {
                if (currentlyDone <= target) break;
                chapter.setCompleted(false);
                chapter.setCompletedAt(null);
                chapterRepository.save(chapter);
                currentlyDone--;
            }
        }

        long total = chapterRepository.countBySubjectId(subject.getId());
        subject.setTotalChapters((int) total);
        subject.setCompletedChapters(target);
    }
}
