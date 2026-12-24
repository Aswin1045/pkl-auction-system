package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "player_predictions")
public class PlayerPrediction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false, unique = true)
    private Player player;

    @Column(name = "predicted_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal predictedPrice;

    @Column(name = "price_range_low", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceRangeLow;

    @Column(name = "price_range_high", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceRangeHigh;

    @Column(name = "uncertainty_std", nullable = false, precision = 12, scale = 2)
    private BigDecimal uncertaintyStd = BigDecimal.ZERO;

    @Column(name = "best_model", length = 60)
    private String bestModel;

    @Column(name = "prediction_mode", nullable = false, length = 40)
    private String predictionMode = "ESTIMATED_VALUATION";

    @Column(name = "model_breakdown_json", columnDefinition = "TEXT")
    private String modelBreakdownJson;

    @Column(name = "feature_importance_json", columnDefinition = "TEXT")
    private String featureImportanceJson;

    @Column(name = "expected_raid_points_season", nullable = false, precision = 8, scale = 2)
    private BigDecimal expectedRaidPointsSeason = BigDecimal.ZERO;

    @Column(name = "expected_tackle_points_season", nullable = false, precision = 8, scale = 2)
    private BigDecimal expectedTacklePointsSeason = BigDecimal.ZERO;

    @Column(name = "expected_overall_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal expectedOverallScore = BigDecimal.ZERO;

    @Column(name = "performance_category", length = 30)
    private String performanceCategory;

    @Column(name = "data_honesty_notice", columnDefinition = "TEXT")
    private String dataHonestyNotice;

    @Column(name = "provenance_label", nullable = false, length = 40)
    private String provenanceLabel = "AI_PREDICTED";

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public PlayerPrediction() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public BigDecimal getPredictedPrice() { return predictedPrice; }
    public void setPredictedPrice(BigDecimal predictedPrice) { this.predictedPrice = predictedPrice; }
    public BigDecimal getPriceRangeLow() { return priceRangeLow; }
    public void setPriceRangeLow(BigDecimal priceRangeLow) { this.priceRangeLow = priceRangeLow; }
    public BigDecimal getPriceRangeHigh() { return priceRangeHigh; }
    public void setPriceRangeHigh(BigDecimal priceRangeHigh) { this.priceRangeHigh = priceRangeHigh; }
    public BigDecimal getUncertaintyStd() { return uncertaintyStd; }
    public void setUncertaintyStd(BigDecimal uncertaintyStd) { this.uncertaintyStd = uncertaintyStd; }
    public String getBestModel() { return bestModel; }
    public void setBestModel(String bestModel) { this.bestModel = bestModel; }
    public String getPredictionMode() { return predictionMode; }
    public void setPredictionMode(String predictionMode) { this.predictionMode = predictionMode; }
    public String getModelBreakdownJson() { return modelBreakdownJson; }
    public void setModelBreakdownJson(String modelBreakdownJson) { this.modelBreakdownJson = modelBreakdownJson; }
    public String getFeatureImportanceJson() { return featureImportanceJson; }
    public void setFeatureImportanceJson(String featureImportanceJson) { this.featureImportanceJson = featureImportanceJson; }
    public BigDecimal getExpectedRaidPointsSeason() { return expectedRaidPointsSeason; }
    public void setExpectedRaidPointsSeason(BigDecimal v) { this.expectedRaidPointsSeason = v; }
    public BigDecimal getExpectedTacklePointsSeason() { return expectedTacklePointsSeason; }
    public void setExpectedTacklePointsSeason(BigDecimal v) { this.expectedTacklePointsSeason = v; }
    public BigDecimal getExpectedOverallScore() { return expectedOverallScore; }
    public void setExpectedOverallScore(BigDecimal v) { this.expectedOverallScore = v; }
    public String getPerformanceCategory() { return performanceCategory; }
    public void setPerformanceCategory(String performanceCategory) { this.performanceCategory = performanceCategory; }
    public String getDataHonestyNotice() { return dataHonestyNotice; }
    public void setDataHonestyNotice(String dataHonestyNotice) { this.dataHonestyNotice = dataHonestyNotice; }
    public String getProvenanceLabel() { return provenanceLabel; }
    public void setProvenanceLabel(String provenanceLabel) { this.provenanceLabel = provenanceLabel; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

