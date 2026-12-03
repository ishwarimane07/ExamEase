package com.examease.controller;

import com.examease.dto.TimetableDtos.PersonalSessionRequest;
import com.examease.dto.TimetableDtos.RescheduleRequest;
import com.examease.dto.TimetableDtos.SessionResponse;
import com.examease.service.StudySessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final StudySessionService sessionService;

    public SessionController(StudySessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PatchMapping("/{id}/complete")
    public SessionResponse complete(@PathVariable Long id) {
        return sessionService.complete(id);
    }

    @PatchMapping("/{id}/skip")
    public SessionResponse skip(@PathVariable Long id) {
        return sessionService.skip(id);
    }

    @PutMapping("/{id}/reschedule")
    public SessionResponse reschedule(@PathVariable Long id,
                                      @Valid @RequestBody RescheduleRequest request) {
        return sessionService.reschedule(id, request);
    }

    @PostMapping("/personal")
    public ResponseEntity<SessionResponse> addPersonal(
            @Valid @RequestBody PersonalSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.addPersonal(request));
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        sessionService.delete(id);
        return Map.of("message", "Session deleted successfully");
    }
}
