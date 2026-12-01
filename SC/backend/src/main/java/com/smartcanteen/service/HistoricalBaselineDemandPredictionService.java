package com.smartcanteen.service;

import com.smartcanteen.dto.PredictionDtos.*;
import com.smartcanteen.entity.FoodItem;
import com.smartcanteen.entity.PredictionItem;
import com.smartcanteen.entity.PredictionRun;
import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentStatus;
import com.smartcanteen.enums.PredictionHorizon;
import com.smartcanteen.repository.FoodItemRepository;
import com.smartcanteen.repository.OrderItemRepository;
import com.smartcanteen.repository.PredictionRunRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
public class HistoricalBaselineDemandPredictionService implements DemandPredictionService {

    public static final String INSUFFICIENT_DATA = "insufficient data";
    private static final String DISCLAIMER =
            "Decision-support estimate based on historical collected & paid orders; not guaranteed demand.";

    private final FoodItemRepository foodItemRepository;
    private final OrderItemRepository orderItemRepository;
    private final PredictionRunRepository predictionRunRepository;
    private final int historyWeeks;
    private final int minPeriods;
    private final String modelVersion;

    public HistoricalBaselineDemandPredictionService(
            FoodItemRepository foodItemRepository,
            OrderItemRepository orderItemRepository,
            PredictionRunRepository predictionRunRepository,
            @Value("${app.prediction.history-weeks:4}") int historyWeeks,
            @Value("${app.prediction.min-periods:2}") int minPeriods,
            @Value("${app.prediction.model-version:v1.0-baseline}") String modelVersion
    ) {
        this.foodItemRepository = foodItemRepository;
        this.orderItemRepository = orderItemRepository;
        this.predictionRunRepository = predictionRunRepository;
        this.historyWeeks = historyWeeks;
        this.minPeriods = minPeriods;
        this.modelVersion = modelVersion;
    }

    @Override
    @Transactional
    public PredictionRunResponse generateDailyForecast(LocalDate targetDate) {
        LocalDate effectiveDate = targetDate != null ? targetDate : LocalDate.now().plusDays(1);
        List<LocalDate> comparableDates = new ArrayList<>();
        for (int w = 1; w <= historyWeeks; w++) {
            comparableDates.add(effectiveDate.minusWeeks(w));
        }

        LocalDate earliest = comparableDates.get(comparableDates.size() - 1);
        LocalDate latest = comparableDates.get(0);
        Map<Long, Map<LocalDate, Integer>> qtyByItemAndDate = loadDailyQuantities(
                earliest.atStartOfDay(),
                latest.plusDays(1).atStartOfDay()
        );

        List<FoodItem> activeItems = foodItemRepository.findByActiveTrueOrderByCategoryAscNameAsc();
        PredictionRun run = new PredictionRun();
        run.setHorizon(PredictionHorizon.DAILY);
        run.setPeriodStart(effectiveDate);
        run.setPeriodEnd(effectiveDate);
        run.setGeneratedAt(LocalDateTime.now());
        run.setMethod("HISTORICAL_WEEKDAY_AVERAGE");
        run.setModelVersion(modelVersion);
        run.setNotes(DISCLAIMER);

        for (FoodItem food : activeItems) {
            Map<LocalDate, Integer> itemDates = qtyByItemAndDate.getOrDefault(food.getId(), Map.of());
            List<Integer> observations = new ArrayList<>();
            for (LocalDate d : comparableDates) {
                Integer q = itemDates.get(d);
                if (q != null && q > 0) {
                    observations.add(q);
                }
            }
            run.addItem(buildPredictionItem(food, observations));
        }

        PredictionRun saved = predictionRunRepository.save(run);
        return toRunResponse(saved);
    }

    @Override
    @Transactional
    public PredictionRunResponse generateWeeklyForecast(LocalDate weekStart) {
        LocalDate effectiveStart = weekStart != null
                ? weekStart
                : LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate effectiveEnd = effectiveStart.plusDays(6);

        return generateWeeklyRunInternal(effectiveStart, effectiveEnd, true);
    }

    private PredictionRunResponse generateWeeklyRunInternal(
            LocalDate weekStart,
            LocalDate weekEnd,
            boolean persist
    ) {
        List<LocalDate> historicalWeekStarts = new ArrayList<>();
        for (int w = 1; w <= historyWeeks; w++) {
            historicalWeekStarts.add(weekStart.minusWeeks(w));
        }

        LocalDate earliest = historicalWeekStarts.get(historicalWeekStarts.size() - 1);
        Map<Long, Map<LocalDate, Integer>> dailyMap = loadDailyQuantities(
                earliest.atStartOfDay(),
                weekStart.atStartOfDay()
        );

        List<FoodItem> activeItems = foodItemRepository.findByActiveTrueOrderByCategoryAscNameAsc();
        PredictionRun run = new PredictionRun();
        run.setHorizon(PredictionHorizon.WEEKLY);
        run.setPeriodStart(weekStart);
        run.setPeriodEnd(weekEnd);
        run.setGeneratedAt(LocalDateTime.now());
        run.setMethod("HISTORICAL_WEEKLY_AVERAGE");
        run.setModelVersion(modelVersion);
        run.setNotes(DISCLAIMER);

        for (FoodItem food : activeItems) {
            Map<LocalDate, Integer> itemDays = dailyMap.getOrDefault(food.getId(), Map.of());
            List<Integer> weeklyObservations = new ArrayList<>();
            for (LocalDate histWeekStart : historicalWeekStarts) {
                int weekSum = 0;
                for (int d = 0; d < 7; d++) {
                    weekSum += itemDays.getOrDefault(histWeekStart.plusDays(d), 0);
                }
                if (weekSum > 0) {
                    weeklyObservations.add(weekSum);
                }
            }
            run.addItem(buildPredictionItem(food, weeklyObservations));
        }

        if (persist) {
            return toRunResponse(predictionRunRepository.save(run));
        }
        return toRunResponse(run);
    }

    @Override
    @Transactional(readOnly = true)
    public PredictionEvaluationResponse evaluateLatestCompletedWeek() {
        LocalDate thisWeekMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate evalStart = thisWeekMonday.minusWeeks(1);
        LocalDate evalEnd = evalStart.plusDays(6);

        PredictionRunResponse baselineForecast = generateWeeklyRunInternal(evalStart, evalEnd, false);
        Map<Long, Map<LocalDate, Integer>> actualDailyMap = loadDailyQuantities(
                evalStart.atStartOfDay(),
                evalEnd.plusDays(1).atStartOfDay()
        );

        List<ItemEvaluationRow> rows = new ArrayList<>();
        double totalAbsError = 0.0;
        int evaluatedCount = 0;
        double totalApe = 0.0;
        int mapeCount = 0;

        for (PredictionItemResponse itemPred : baselineForecast.items()) {
            Map<LocalDate, Integer> itemDays = actualDailyMap.getOrDefault(itemPred.foodItemId(), Map.of());
            int actualQty = itemDays.values().stream().mapToInt(Integer::intValue).sum();

            Integer absErr = null;
            if (itemPred.predictedQuantity() != null) {
                absErr = Math.abs(itemPred.predictedQuantity() - actualQty);
                totalAbsError += absErr;
                evaluatedCount++;
                if (actualQty > 0) {
                    totalApe += (absErr.doubleValue() / actualQty) * 100.0;
                    mapeCount++;
                }
            }

            rows.add(new ItemEvaluationRow(
                    itemPred.foodItemId(),
                    itemPred.itemName(),
                    itemPred.predictedQuantity(),
                    actualQty,
                    absErr,
                    itemPred.statusMessage()
            ));
        }

        Double overallMae = evaluatedCount > 0 ? roundTwoDecimals(totalAbsError / evaluatedCount) : null;
        Double overallMape = mapeCount > 0 ? roundTwoDecimals(totalApe / mapeCount) : null;

        return new PredictionEvaluationResponse(
                evalStart,
                evalEnd,
                "HISTORICAL_WEEKLY_AVERAGE",
                modelVersion,
                evaluatedCount,
                overallMae,
                overallMape,
                "Held-out evaluation on the most recent completed week (forecast generated strictly from prior weeks).",
                rows
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<PredictionRunResponse> getRecentRuns() {
        return predictionRunRepository.findTop10ByOrderByGeneratedAtDesc()
                .stream()
                .map(this::toRunResponse)
                .toList();
    }

    private PredictionItem buildPredictionItem(FoodItem food, List<Integer> observations) {
        PredictionItem pi = new PredictionItem();
        pi.setFoodItem(food);
        pi.setPeriodsUsed(observations.size());

        if (observations.size() < minPeriods) {
            pi.setPredictedQuantity(null);
            pi.setLowerBound(null);
            pi.setUpperBound(null);
            pi.setStatusMessage(INSUFFICIENT_DATA);
            return pi;
        }

        double avg = observations.stream().mapToInt(Integer::intValue).average().orElse(0.0);
        int predicted = Math.max(0, (int) Math.round(avg));
        int min = observations.stream().mapToInt(Integer::intValue).min().orElse(predicted);
        int max = observations.stream().mapToInt(Integer::intValue).max().orElse(predicted);

        pi.setPredictedQuantity(predicted);
        pi.setLowerBound(min);
        pi.setUpperBound(max);
        pi.setStatusMessage("OK");
        return pi;
    }

    private Map<Long, Map<LocalDate, Integer>> loadDailyQuantities(LocalDateTime start, LocalDateTime end) {
        List<Object[]> rows = orderItemRepository.findCompletedOrderQuantitiesBetween(
                OrderStatus.COLLECTED,
                PaymentStatus.PAID,
                start,
                end
        );

        Map<Long, Map<LocalDate, Integer>> result = new HashMap<>();
        for (Object[] row : rows) {
            Long foodId = ((Number) row[0]).longValue();
            LocalDateTime createdAt = (LocalDateTime) row[1];
            int qty = ((Number) row[2]).intValue();
            LocalDate date = createdAt.toLocalDate();

            result.computeIfAbsent(foodId, k -> new HashMap<>())
                    .merge(date, qty, Integer::sum);
        }
        return result;
    }

    private PredictionRunResponse toRunResponse(PredictionRun run) {
        List<PredictionItemResponse> itemDtos = run.getItems().stream()
                .map(pi -> new PredictionItemResponse(
                        pi.getFoodItem().getId(),
                        pi.getFoodItem().getName(),
                        pi.getFoodItem().getCategory(),
                        pi.getPredictedQuantity(),
                        pi.getLowerBound(),
                        pi.getUpperBound(),
                        pi.getStatusMessage(),
                        pi.getPeriodsUsed()
                ))
                .toList();

        return new PredictionRunResponse(
                run.getId(),
                run.getHorizon(),
                run.getPeriodStart(),
                run.getPeriodEnd(),
                run.getGeneratedAt(),
                run.getMethod(),
                run.getModelVersion(),
                run.getNotes() != null ? run.getNotes() : DISCLAIMER,
                itemDtos
        );
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
