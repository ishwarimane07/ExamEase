package com.examease.repository;

import com.examease.entity.Chapter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChapterRepository extends JpaRepository<Chapter, Long> {

    List<Chapter> findBySubjectIdOrderByChapterNumberAsc(Long subjectId);

    Optional<Chapter> findByIdAndSubjectUserId(Long id, Long userId);

    long countBySubjectId(Long subjectId);

    long countBySubjectIdAndCompletedTrue(Long subjectId);

    boolean existsBySubjectIdAndChapterNumber(Long subjectId, int chapterNumber);

    boolean existsBySubjectIdAndChapterNumberAndIdNot(Long subjectId, int chapterNumber, Long id);

    @Modifying
    @Query("delete from Chapter c where c.subject.id = :subjectId")
    void deleteBySubjectId(@Param("subjectId") Long subjectId);
}
