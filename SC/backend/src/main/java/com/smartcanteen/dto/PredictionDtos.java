package com.smartcanteen.dto;

import com.smartcanteen.enums.PredictionHorizon;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PredictionDtos {

    private PredictionDtos() {}

    public record PredictionItemResponse(
            Long foodItemId,
            String itemName,
            String category,
            Integer predictedQuantity,
            Integer lowerBound,
            Integer upperBound,
            String statusMessage,
            int periodsUsed
    ) {}

    public record PredictionRunResponse(
            Long id,
            PredictionHorizon horizon,
            LocalDate periodStart,
            LocalDate periodEnd,
            LocalDateTime generatedAt,
            String method,
            String modelVersion,
            String disclaimer,
            List<PredictionItemResponse> items
    ) {}

    public record ItemEvaluationRow(
            Long foodItemId,
            String itemName,
            Integer predictedQuantity,
            int actualQuantity,
            Integer absoluteError,
            String statusMessage
    ) {}

    public record PredictionEvaluationResponse(
            LocalDate evaluatedPeriodStart,
            LocalDate evaluatedPeriodEnd,
            String method,
            String modelVersion,
            int evaluatedItemCount,
            Double overallMae,
            Double overallMape,
            String disclaimer,
            List<ItemEvaluationRow> items
    ) {}
}
