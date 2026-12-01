package com.smartcanteen.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "prediction_items", indexes = {
        @Index(name = "idx_prediction_items_run", columnList = "prediction_run_id"),
        @Index(name = "idx_prediction_items_food", columnList = "food_item_id")
})
public class PredictionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prediction_run_id", nullable = false)
    private PredictionRun predictionRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_item_id", nullable = false)
    private FoodItem foodItem;

    @Column(name = "predicted_quantity")
    private Integer predictedQuantity;

    @Column(name = "lower_bound")
    private Integer lowerBound;

    @Column(name = "upper_bound")
    private Integer upperBound;

    @Column(name = "status_message", nullable = false, length = 50)
    private String statusMessage = "OK";

    @Column(name = "periods_used", nullable = false)
    private Integer periodsUsed = 0;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PredictionRun getPredictionRun() {
        return predictionRun;
    }

    public void setPredictionRun(PredictionRun predictionRun) {
        this.predictionRun = predictionRun;
    }

    public FoodItem getFoodItem() {
        return foodItem;
    }

    public void setFoodItem(FoodItem foodItem) {
        this.foodItem = foodItem;
    }

    public Integer getPredictedQuantity() {
        return predictedQuantity;
    }

    public void setPredictedQuantity(Integer predictedQuantity) {
        this.predictedQuantity = predictedQuantity;
    }

    public Integer getLowerBound() {
        return lowerBound;
    }

    public void setLowerBound(Integer lowerBound) {
        this.lowerBound = lowerBound;
    }

    public Integer getUpperBound() {
        return upperBound;
    }

    public void setUpperBound(Integer upperBound) {
        this.upperBound = upperBound;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public Integer getPeriodsUsed() {
        return periodsUsed;
    }

    public void setPeriodsUsed(Integer periodsUsed) {
        this.periodsUsed = periodsUsed;
    }
}
