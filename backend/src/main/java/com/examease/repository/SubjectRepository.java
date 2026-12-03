package com.examease.repository;

import com.examease.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findByUserIdOrderByCreatedAtAsc(Long userId);

    Optional<Subject> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    boolean existsByUserIdAndSubjectCodeIgnoreCase(Long userId, String subjectCode);

    boolean existsByUserIdAndSubjectCodeIgnoreCaseAndIdNot(Long userId, String subjectCode, Long id);

    @Modifying
    @Query("delete from Subject s where s.id = :id")
    void hardDeleteById(@Param("id") Long id);
}
