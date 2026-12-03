package com.examease.service;

import com.examease.dto.PreferenceDtos.PreferenceRequest;
import com.examease.dto.PreferenceDtos.PreferenceResponse;
import com.examease.entity.StudentPreferences;
import com.examease.entity.User;
import com.examease.repository.StudentPreferencesRepository;
import com.examease.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenceService {

    private final StudentPreferencesRepository repository;
    private final CurrentUser currentUser;

    public PreferenceService(StudentPreferencesRepository repository, CurrentUser currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    @Transactional
    public StudentPreferences getOrCreate(User user) {
        return repository.findByUserId(user.getId()).orElseGet(() -> {
            StudentPreferences prefs = new StudentPreferences();
            prefs.setUser(user);
            return repository.save(prefs);
        });
    }

    public PreferenceResponse get() {
        return toResponse(getOrCreate(currentUser.get()));
    }

    @Transactional
    public PreferenceResponse update(PreferenceRequest request) {
        if (!request.preferredEndTime().isAfter(request.preferredStartTime())) {
            throw com.examease.exception.ApiException.badRequest("End time must be after start time");
        }
        StudentPreferences prefs = getOrCreate(currentUser.get());
        prefs.setDailyStudyHours(request.dailyStudyHours());
        prefs.setWeekendStudyHours(request.weekendStudyHours());
        prefs.setPreferredStartTime(request.preferredStartTime());
        prefs.setPreferredEndTime(request.preferredEndTime());
        prefs.setSessionLengthMinutes(request.sessionLengthMinutes());
        prefs.setBreakDurationMinutes(request.breakDurationMinutes());
        prefs.setRevisionDaysBeforeExam(request.revisionDaysBeforeExam());
        prefs.setIncludeWeekends(request.includeWeekends());
        prefs.setReminderMinutesBefore(request.reminderMinutesBefore());
        prefs.setNotificationsEnabled(request.notificationsEnabled());
        prefs.setPreferredStudyPeriod(request.preferredStudyPeriod());
        prefs = repository.save(prefs);
        return toResponse(prefs);
    }

    public PreferenceResponse toResponse(StudentPreferences prefs) {
        return new PreferenceResponse(
                prefs.getId(),
                prefs.getDailyStudyHours(),
                prefs.getWeekendStudyHours(),
                prefs.getPreferredStartTime(),
                prefs.getPreferredEndTime(),
                prefs.getSessionLengthMinutes(),
                prefs.getBreakDurationMinutes(),
                prefs.getRevisionDaysBeforeExam(),
                prefs.isIncludeWeekends(),
                prefs.getReminderMinutesBefore(),
                prefs.isNotificationsEnabled(),
                prefs.getPreferredStudyPeriod()
        );
    }
}
