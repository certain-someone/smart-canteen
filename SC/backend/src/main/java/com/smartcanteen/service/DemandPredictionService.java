package com.smartcanteen.service;

import com.smartcanteen.dto.PredictionDtos.PredictionEvaluationResponse;
import com.smartcanteen.dto.PredictionDtos.PredictionRunResponse;
import java.time.LocalDate;
import java.util.List;

public interface DemandPredictionService {
    PredictionRunResponse generateDailyForecast(LocalDate targetDate);
    PredictionRunResponse generateWeeklyForecast(LocalDate weekStart);
    PredictionEvaluationResponse evaluateLatestCompletedWeek();
    List<PredictionRunResponse> getRecentRuns();
}
