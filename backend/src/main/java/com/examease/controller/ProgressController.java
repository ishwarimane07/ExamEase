package com.examease.controller;

import com.examease.dto.ProgressDtos.LogProgressRequest;
import com.examease.dto.ProgressDtos.ProgressResponse;
import com.examease.service.ProgressService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping
    public ProgressResponse progress() {
        return progressService.get();
    }

    @PostMapping("/log")
    public Map<String, String> log(@RequestBody LogProgressRequest request) {
        progressService.log(request);
        return Map.of("message", "Study progress logged");
    }
}
