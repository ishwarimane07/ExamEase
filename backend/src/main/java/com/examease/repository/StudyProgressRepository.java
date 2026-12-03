package com.examease.repository;

import com.examease.entity.StudyProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyProgressRepository extends JpaRepository<StudyProgress, Long> {

    Optional<StudyProgress> findByUserIdAndSubjectIdAndProgressDate(
            Long userId, Long subjectId, LocalDate date);

    List<StudyProgress> findByUserIdAndProgressDateBetweenOrderByProgressDateAsc(
            Long userId, LocalDate from, LocalDate to);

    @Query("select coalesce(sum(p.hoursStudied), 0) from StudyProgress p " +
            "where p.user.id = :userId and p.progressDate between :from and :to")
    double sumHours(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Modifying
    @Query("delete from StudyProgress p where p.subject.id = :subjectId")
    void deleteBySubjectId(@Param("subjectId") Long subjectId);
}
