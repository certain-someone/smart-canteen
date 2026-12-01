package com.smartcanteen.entity;

import com.smartcanteen.enums.PredictionHorizon;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "prediction_runs", indexes = {
        @Index(name = "idx_prediction_runs_horizon_period", columnList = "horizon, period_start, period_end")
})
public class PredictionRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PredictionHorizon horizon;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @Column(nullable = false, length = 80)
    private String method;

    @Column(name = "model_version", nullable = false, length = 30)
    private String modelVersion;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "predictionRun", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PredictionItem> items = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.generatedAt == null) {
            this.generatedAt = LocalDateTime.now();
        }
    }

    public void addItem(PredictionItem item) {
        items.add(item);
        item.setPredictionRun(this);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PredictionHorizon getHorizon() {
        return horizon;
    }

    public void setHorizon(PredictionHorizon horizon) {
        this.horizon = horizon;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(String modelVersion) {
        this.modelVersion = modelVersion;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public List<PredictionItem> getItems() {
        return items;
    }

    public void setItems(List<PredictionItem> items) {
        this.items = items;
    }
}
