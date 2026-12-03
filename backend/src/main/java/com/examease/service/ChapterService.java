package com.examease.service;

import com.examease.dto.ChapterDtos.ChapterRequest;
import com.examease.dto.ChapterDtos.ChapterResponse;
import com.examease.entity.Chapter;
import com.examease.entity.Subject;
import com.examease.entity.User;
import com.examease.exception.ApiException;
import com.examease.repository.ChapterRepository;
import com.examease.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChapterService {

    private final ChapterRepository chapterRepository;
    private final SubjectService subjectService;
    private final CurrentUser currentUser;

    public ChapterService(ChapterRepository chapterRepository,
                          SubjectService subjectService,
                          CurrentUser currentUser) {
        this.chapterRepository = chapterRepository;
        this.subjectService = subjectService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<ChapterResponse> list(Long subjectId) {
        User user = currentUser.get();
        subjectService.owned(subjectId, user.getId());
        return chapterRepository.findBySubjectIdOrderByChapterNumberAsc(subjectId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ChapterResponse create(Long subjectId, ChapterRequest request) {
        User user = currentUser.get();
        Subject subject = subjectService.owned(subjectId, user.getId());

        if (chapterRepository.existsBySubjectIdAndChapterNumber(subjectId, request.chapterNumber())) {
            throw ApiException.conflict("Chapter number " + request.chapterNumber() + " already exists");
        }

        Chapter chapter = new Chapter();
        chapter.setSubject(subject);
        chapter.setChapterNumber(request.chapterNumber());
        chapter.setTitle(request.title().trim());
        chapter.setCompleted(request.completed());
        chapter.setCompletedAt(request.completed() ? LocalDateTime.now() : null);
        chapter = chapterRepository.save(chapter);

        subjectService.syncFromChapters(subject);
        return toResponse(chapter);
    }

    @Transactional
    public ChapterResponse update(Long chapterId, ChapterRequest request) {
        User user = currentUser.get();
        Chapter chapter = owned(chapterId, user.getId());
        Long subjectId = chapter.getSubject().getId();

        if (chapterRepository.existsBySubjectIdAndChapterNumberAndIdNot(
                subjectId, request.chapterNumber(), chapterId)) {
            throw ApiException.conflict("Chapter number " + request.chapterNumber() + " already exists");
        }

        chapter.setChapterNumber(request.chapterNumber());
        chapter.setTitle(request.title().trim());
        setCompleted(chapter, request.completed());
        chapter = chapterRepository.save(chapter);

        subjectService.syncFromChapters(chapter.getSubject());
        return toResponse(chapter);
    }

    @Transactional
    public ChapterResponse toggle(Long chapterId) {
        User user = currentUser.get();
        Chapter chapter = owned(chapterId, user.getId());
        setCompleted(chapter, !chapter.isCompleted());
        chapter = chapterRepository.save(chapter);
        subjectService.syncFromChapters(chapter.getSubject());
        return toResponse(chapter);
    }

    @Transactional
    public void delete(Long chapterId) {
        User user = currentUser.get();
        Chapter chapter = owned(chapterId, user.getId());
        Subject subject = chapter.getSubject();
        chapterRepository.delete(chapter);
        chapterRepository.flush();
        subjectService.syncFromChapters(subject);
    }

    private Chapter owned(Long chapterId, Long userId) {
        return chapterRepository.findByIdAndSubjectUserId(chapterId, userId)
                .orElseThrow(() -> ApiException.notFound("Chapter not found"));
    }

    private void setCompleted(Chapter chapter, boolean completed) {
        if (completed && !chapter.isCompleted()) {
            chapter.setCompletedAt(LocalDateTime.now());
        } else if (!completed) {
            chapter.setCompletedAt(null);
        }
        chapter.setCompleted(completed);
    }

    private ChapterResponse toResponse(Chapter chapter) {
        return new ChapterResponse(
                chapter.getId(),
                chapter.getSubject().getId(),
                chapter.getChapterNumber(),
                chapter.getTitle(),
                chapter.isCompleted(),
                chapter.getCompletedAt()
        );
    }
}
