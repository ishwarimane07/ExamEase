package com.examease.repository;

import com.examease.entity.SessionStatus;
import com.examease.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {

    List<StudySession> findByUserIdAndSessionDateOrderByStartTimeAsc(Long userId, LocalDate date);

    List<StudySession> findByUserIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
            Long userId, LocalDate from, LocalDate to);

    List<StudySession> findByUserIdAndStatusAndSessionDateBefore(
            Long userId, SessionStatus status, LocalDate date);

    Optional<StudySession> findByIdAndUserId(Long id, Long userId);

    List<StudySession> findByUserIdAndSessionDateGreaterThanEqualAndGeneratedTrue(
            Long userId, LocalDate date);

    List<StudySession> findByUserIdAndSubjectIdOrderBySessionDateDesc(Long userId, Long subjectId);

    @Query("select coalesce(sum(s.durationMinutes), 0) from StudySession s " +
            "where s.user.id = :userId and s.sessionDate = :date " +
            "and s.sessionType <> com.examease.entity.SessionType.BREAK")
    long plannedMinutes(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Query("select coalesce(sum(s.durationMinutes), 0) from StudySession s " +
            "where s.user.id = :userId and s.sessionDate = :date and s.status = com.examease.entity.SessionStatus.COMPLETED " +
            "and s.sessionType <> com.examease.entity.SessionType.BREAK")
    long completedMinutes(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Query("select count(s) from StudySession s where s.user.id = :userId " +
            "and s.sessionDate = :date and s.sessionType <> com.examease.entity.SessionType.BREAK")
    long sessionCount(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Query("select coalesce(sum(s.durationMinutes), 0) from StudySession s " +
            "where s.user.id = :userId and s.status = com.examease.entity.SessionStatus.COMPLETED " +
            "and s.sessionType <> com.examease.entity.SessionType.BREAK")
    long totalCompletedMinutes(@Param("userId") Long userId);

    @Query("select coalesce(sum(s.durationMinutes), 0) from StudySession s " +
            "where s.user.id = :userId " +
            "and s.sessionType <> com.examease.entity.SessionType.BREAK")
    long totalPlannedMinutesAll(@Param("userId") Long userId);

    @Query("select coalesce(sum(s.durationMinutes), 0) from StudySession s " +
            "where s.user.id = :userId and s.subject.id = :subjectId " +
            "and s.status = com.examease.entity.SessionStatus.COMPLETED")
    long completedMinutesForSubject(@Param("userId") Long userId, @Param("subjectId") Long subjectId);

    List<StudySession> findByUserIdAndSessionDateGreaterThanEqualOrderBySessionDateAscStartTimeAsc(
            Long userId, LocalDate date);

    @Modifying
    @Query("delete from StudySession s where s.user.id = :userId and s.generated = true " +
            "and s.sessionDate >= :from and s.status = com.examease.entity.SessionStatus.PLANNED")
    int deleteFutureGeneratedPlanned(@Param("userId") Long userId, @Param("from") LocalDate from);

    @Modifying
    @Query("delete from StudySession s where s.user.id = :userId and s.generated = true and s.sessionDate >= :from")
    int deleteFutureGenerated(@Param("userId") Long userId, @Param("from") LocalDate from);

    @Modifying
    @Query("delete from StudySession s where s.subject.id = :subjectId")
    void deleteBySubjectId(@Param("subjectId") Long subjectId);
}
