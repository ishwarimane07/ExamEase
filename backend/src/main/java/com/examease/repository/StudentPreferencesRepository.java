package com.examease.repository;

import com.examease.entity.StudentPreferences;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentPreferencesRepository extends JpaRepository<StudentPreferences, Long> {

    Optional<StudentPreferences> findByUserId(Long userId);
}
