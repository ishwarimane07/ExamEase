package com.examease.repository;

import com.examease.entity.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    Optional<Exam> findBySubjectId(Long subjectId);

    List<Exam> findBySubjectUserIdOrderByExamDateAscStartTimeAsc(Long userId);

    List<Exam> findBySubjectUserIdAndExamDateGreaterThanEqualOrderByExamDateAscStartTimeAsc(
            Long userId, LocalDate date);

    @Query("select e from Exam e where e.subject.user.id = :userId and e.examDate = :date order by e.startTime")
    List<Exam> findForUserOnDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Query("select e from Exam e where e.subject.id = :subjectId and e.subject.user.id = :userId")
    Optional<Exam> findOwned(@Param("subjectId") Long subjectId, @Param("userId") Long userId);

    Optional<Exam> findByIdAndSubjectUserId(Long id, Long userId);

    long countBySubjectUserIdAndExamDateGreaterThanEqual(Long userId, LocalDate date);

    void deleteBySubjectId(Long subjectId);
}
