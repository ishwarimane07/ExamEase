package com.examease.controller;

import com.examease.dto.ChapterDtos.ChapterRequest;
import com.examease.dto.ChapterDtos.ChapterResponse;
import com.examease.service.ChapterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChapterController {

    private final ChapterService chapterService;

    public ChapterController(ChapterService chapterService) {
        this.chapterService = chapterService;
    }

    @GetMapping("/subjects/{subjectId}/chapters")
    public List<ChapterResponse> list(@PathVariable Long subjectId) {
        return chapterService.list(subjectId);
    }

    @PostMapping("/subjects/{subjectId}/chapters")
    public ResponseEntity<ChapterResponse> create(@PathVariable Long subjectId,
                                                  @Valid @RequestBody ChapterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chapterService.create(subjectId, request));
    }

    @PutMapping("/chapters/{id}")
    public ChapterResponse update(@PathVariable Long id,
                                  @Valid @RequestBody ChapterRequest request) {
        return chapterService.update(id, request);
    }

    @PatchMapping("/chapters/{id}/toggle")
    public ChapterResponse toggle(@PathVariable Long id) {
        return chapterService.toggle(id);
    }

    @DeleteMapping("/chapters/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        chapterService.delete(id);
        return Map.of("message", "Chapter deleted successfully");
    }
}
