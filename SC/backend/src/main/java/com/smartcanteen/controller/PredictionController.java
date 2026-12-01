package com.smartcanteen.controller;

import com.smartcanteen.dto.PredictionDtos.PredictionEvaluationResponse;
import com.smartcanteen.dto.PredictionDtos.PredictionRunResponse;
import com.smartcanteen.service.DemandPredictionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/predictions")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
public class PredictionController {

    private final DemandPredictionService demandPredictionService;

    public PredictionController(DemandPredictionService demandPredictionService) {
        this.demandPredictionService = demandPredictionService;
    }

    @GetMapping("/daily")
    public ResponseEntity<PredictionRunResponse> getDailyPrediction(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(demandPredictionService.generateDailyForecast(date));
    }

    @GetMapping("/weekly")
    public ResponseEntity<PredictionRunResponse> getWeeklyPrediction(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart
    ) {
        return ResponseEntity.ok(demandPredictionService.generateWeeklyForecast(weekStart));
    }

    @GetMapping("/evaluate")
    public ResponseEntity<PredictionEvaluationResponse> evaluateLatestWeek() {
        return ResponseEntity.ok(demandPredictionService.evaluateLatestCompletedWeek());
    }

    @GetMapping("/runs")
    public ResponseEntity<List<PredictionRunResponse>> recentRuns() {
        return ResponseEntity.ok(demandPredictionService.getRecentRuns());
    }
}
