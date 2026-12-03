package com.examease.controller;

import com.examease.dto.TimetableDtos.*;
import com.examease.service.StudySessionService;
import com.examease.service.TimetableGenerator;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/timetable")
public class TimetableController {

    private final TimetableGenerator timetableGenerator;
    private final StudySessionService sessionService;

    public TimetableController(TimetableGenerator timetableGenerator,
                               StudySessionService sessionService) {
        this.timetableGenerator = timetableGenerator;
        this.sessionService = sessionService;
    }

    @PostMapping("/generate")
    public GenerateResponse generate(@RequestBody(required = false) GenerateRequest request) {
        return timetableGenerator.generate(request);
    }

    @GetMapping("/daily")
    public DailyPlanResponse daily(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return sessionService.daily(date);
    }

    @GetMapping("/weekly")
    public WeeklyPlanResponse weekly(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate) {
        return sessionService.weekly(startDate);
    }

    @PostMapping("/rebalance")
    public RebalanceResponse rebalance() {
        return sessionService.rebalance();
    }
}
