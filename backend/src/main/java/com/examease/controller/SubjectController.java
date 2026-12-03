package com.examease.controller;

import com.examease.dto.SubjectDtos.ProgressUpdateRequest;
import com.examease.dto.SubjectDtos.SubjectRequest;
import com.examease.dto.SubjectDtos.SubjectResponse;
import com.examease.service.SubjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping
    public List<SubjectResponse> list() {
        return subjectService.list();
    }

    @GetMapping("/{id}")
    public SubjectResponse get(@PathVariable Long id) {
        return subjectService.get(id);
    }

    @PostMapping
    public ResponseEntity<SubjectResponse> create(@Valid @RequestBody SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subjectService.create(request));
    }

    @PutMapping("/{id}")
    public SubjectResponse update(@PathVariable Long id,
                                  @Valid @RequestBody SubjectRequest request) {
        return subjectService.update(id, request);
    }

    @PatchMapping("/{id}/progress")
    public SubjectResponse updateProgress(@PathVariable Long id,
                                          @Valid @RequestBody ProgressUpdateRequest request) {
        return subjectService.updateProgress(id, request.completedChapters(), request.confidenceLevel());
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        subjectService.delete(id);
        return Map.of("message", "Subject deleted successfully");
    }
}
