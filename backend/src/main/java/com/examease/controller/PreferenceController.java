package com.examease.controller;

import com.examease.dto.PreferenceDtos.PreferenceRequest;
import com.examease.dto.PreferenceDtos.PreferenceResponse;
import com.examease.service.PreferenceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/preferences")
public class PreferenceController {

    private final PreferenceService preferenceService;

    public PreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping
    public PreferenceResponse get() {
        return preferenceService.get();
    }

    @PutMapping
    public PreferenceResponse update(@Valid @RequestBody PreferenceRequest request) {
        return preferenceService.update(request);
    }
}
