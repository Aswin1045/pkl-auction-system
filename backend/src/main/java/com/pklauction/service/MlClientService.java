package com.pklauction.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pklauction.domain.Player;
import com.pklauction.domain.PlayerPrediction;
import com.pklauction.domain.PlayerRating;
import com.pklauction.domain.PlayerStatistics;
import com.pklauction.repository.PlayerPredictionRepository;
import com.pklauction.repository.PlayerRatingRepository;
import com.pklauction.repository.PlayerStatisticsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class MlClientService {

    private static final Logger log = LoggerFactory.getLogger(MlClientService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final PlayerPredictionRepository predictionRepo;
    private final PlayerStatisticsRepository statsRepo;
    private final PlayerRatingRepository ratingRepo;

    public MlClientService(
        @Value("${app.ml-service.url:http://localhost:8000}") String mlUrl,
        @Value("${app.ml-service.timeout-ms:4000}") int timeoutMs,
        ObjectMapper objectMapper,
        PlayerPredictionRepository predictionRepo,
        PlayerStatisticsRepository statsRepo,
        PlayerRatingRepository ratingRepo
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.restClient = RestClient.builder()
            .baseUrl(mlUrl)
            .requestFactory(factory)
            .build();
        this.objectMapper = objectMapper;
        this.predictionRepo = predictionRepo;
        this.statsRepo = statsRepo;
        this.ratingRepo = ratingRepo;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getModelInfo() {
        try {
            Map<String, Object> info = restClient.get()
                .uri("/model-info")
                .retrieve()
                .body(Map.class);
            if (info != null) return info;
        } catch (Exception ex) {
            log.warn("ML service /model-info unreachable: {}", ex.getMessage());
        }
        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("status", "FALLBACK_LOCAL");
        fallback.put("xgboost_available", false);
        fallback.put("sample_size_verified_prices", 0);
        fallback.put("best_price_model", "EstimatedValuationFormula");
        fallback.put("price_models", List.of());
        fallback.put("feature_importance", List.of());
        fallback.put("data_honesty_notice",
            "Python ML microservice is currently offline; transparent formula-based valuation is active.");
        return fallback;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> callPredictPrice(Map<String, Object> payload) {
        try {
            return restClient.post()
                .uri("/predict/price")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);
        } catch (Exception ex) {
            log.warn("ML service /predict/price fallback triggered: {}", ex.getMessage());
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> callPredictPerformance(Map<String, Object> payload) {
        try {
            return restClient.post()
                .uri("/predict/performance")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);
        } catch (Exception ex) {
            log.warn("ML service /predict/performance fallback triggered: {}", ex.getMessage());
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> callRecommendPlayers(Map<String, Object> payload) {
        try {
            return restClient.post()
                .uri("/recommend/players")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);
        } catch (Exception ex) {
            log.warn("ML service /recommend/players fallback triggered: {}", ex.getMessage());
            return null;
        }
    }

    @Transactional
    public PlayerPrediction refreshAndSavePrediction(Player player, PlayerStatistics stats, PlayerRating rating) {
        if (stats == null) {
            stats = statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(player.getId()).orElse(null);
        }
        if (rating == null) {
            rating = ratingRepo.findByPlayerId(player.getId()).orElse(null);
        }
        Map<String, Object> payload = buildPlayerPayload(player, stats, rating);
        Map<String, Object> priceResp = callPredictPrice(payload);
        Map<String, Object> perfResp = callPredictPerformance(payload);

        PlayerPrediction pred = predictionRepo.findByPlayerId(player.getId()).orElseGet(PlayerPrediction::new);
        pred.setPlayer(player);

        double overall = rating != null ? rating.getOverallRating().doubleValue() : 70.0;
        double basePrice = player.getBasePrice().doubleValue();

        if (priceResp != null && priceResp.get("predicted_price_lakhs") != null) {
            pred.setPredictedPrice(toBd(priceResp.get("predicted_price_lakhs")));
            pred.setPriceRangeLow(toBd(priceResp.get("price_range_low_lakhs")));
            pred.setPriceRangeHigh(toBd(priceResp.get("price_range_high_lakhs")));
            pred.setUncertaintyStd(toBd(priceResp.get("uncertainty_std_lakhs")));
            pred.setBestModel(String.valueOf(priceResp.get("best_model")));
            pred.setPredictionMode(String.valueOf(priceResp.get("prediction_mode")));
            pred.setDataHonestyNotice(String.valueOf(priceResp.get("data_honesty_notice")));
            pred.setModelBreakdownJson(toJson(priceResp.get("model_breakdown")));
            pred.setFeatureImportanceJson(toJson(priceResp.get("feature_importance")));
        } else {
            double est = estimateLocalPrice(player, overall, basePrice);
            double spread = Math.max(12.0, est * 0.20);
            pred.setPredictedPrice(bd(est));
            pred.setPriceRangeLow(bd(Math.max(basePrice, est - spread)));
            pred.setPriceRangeHigh(bd(Math.min(300.0, est + spread)));
            pred.setUncertaintyStd(bd(spread));
            pred.setBestModel("EstimatedValuationFormula");
            pred.setPredictionMode("ESTIMATED_VALUATION");
            pred.setDataHonestyNotice(
                "Estimated using transparent rating, age, and position valuation formula while Python ML service is offline."
            );
            pred.setModelBreakdownJson(toJson(Map.of("EstimatedValuationFormula", est)));
            pred.setFeatureImportanceJson(toJson(List.of(
                Map.of("feature", "overall_rating", "importance", 0.45),
                Map.of("feature", "age", "importance", 0.20),
                Map.of("feature", "position", "importance", 0.20),
                Map.of("feature", "base_price", "importance", 0.15)
            )));
        }

        if (perfResp != null && perfResp.get("expected_overall_score") != null) {
            pred.setExpectedRaidPointsSeason(toBd(perfResp.get("expected_raid_points_per_season")));
            pred.setExpectedTacklePointsSeason(toBd(perfResp.get("expected_tackle_points_per_season")));
            pred.setExpectedOverallScore(toBd(perfResp.get("expected_overall_score")));
            pred.setPerformanceCategory(String.valueOf(perfResp.get("performance_category")));
        } else {
            double avgRaid = stats != null ? stats.getAverageRaidPoints().doubleValue() : 0.0;
            double avgTackle = stats != null ? stats.getAverageTacklePoints().doubleValue() : 0.0;
            pred.setExpectedRaidPointsSeason(bd(avgRaid * 22.0));
            pred.setExpectedTacklePointsSeason(bd(avgTackle * 22.0));
            pred.setExpectedOverallScore(bd(overall));
            pred.setPerformanceCategory(RatingService.categorize(overall));
        }

        pred.setProvenanceLabel("AI_PREDICTED");
        pred.setUpdatedAt(Instant.now());
        return predictionRepo.save(pred);
    }

    public Map<String, Object> buildPlayerPayload(Player player, PlayerStatistics stats, PlayerRating rating) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("player_id", player.getId());
        m.put("player_name", player.getPlayerName());
        m.put("age", player.getAge() != null ? player.getAge() : 25);
        m.put("position", player.getPosition().name());
        m.put("matches_played", stats != null ? stats.getMatchesPlayed() : 0);
        m.put("total_raid_points", stats != null ? stats.getTotalRaidPoints() : 0);
        m.put("total_tackle_points", stats != null ? stats.getTotalTacklePoints() : 0);
        m.put("successful_raids", stats != null ? stats.getSuccessfulRaids() : 0);
        m.put("unsuccessful_raids", stats != null ? stats.getUnsuccessfulRaids() : 0);
        m.put("successful_tackles", stats != null ? stats.getSuccessfulTackles() : 0);
        m.put("super_raids", stats != null ? stats.getSuperRaids() : 0);
        m.put("super_tackles", stats != null ? stats.getSuperTackles() : 0);
        m.put("raid_success_rate", stats != null ? stats.getRaidSuccessRate().doubleValue() : 0);
        m.put("tackle_success_rate", stats != null ? stats.getTackleSuccessRate().doubleValue() : 0);
        m.put("average_raid_points", stats != null ? stats.getAverageRaidPoints().doubleValue() : 0);
        m.put("average_tackle_points", stats != null ? stats.getAverageTacklePoints().doubleValue() : 0);
        m.put("consistency_rating", stats != null ? stats.getConsistencyInput().doubleValue() : 70.0);
        m.put("overall_rating", rating != null ? rating.getOverallRating().doubleValue() : null);
        m.put("base_price_lakhs", player.getBasePrice().doubleValue());
        m.put("previous_auction_price_lakhs",
            player.getHistoricalAuctionPrice() != null ? player.getHistoricalAuctionPrice().doubleValue() : null);
        return m;
    }

    public Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    public List<Map<String, Object>> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private double estimateLocalPrice(Player p, double overall, double basePrice) {
        int age = p.getAge() != null ? p.getAge() : 25;
        double ageFactor = (age >= 22 && age <= 27) ? 1.15 : (age <= 30 ? 0.96 : 0.80);
        double posMult = switch (p.getPosition()) {
            case ALL_ROUNDER -> 1.14;
            case RAIDER -> 1.06;
            case DEFENDER -> 0.95;
        };
        double val = Math.max(basePrice, Math.max(0.0, overall - 48.0) * 3.1 * ageFactor * posMult);
        if (p.getHistoricalAuctionPrice() != null) {
            val = 0.65 * val + 0.35 * p.getHistoricalAuctionPrice().doubleValue();
        }
        return Math.max(basePrice, Math.min(260.0, val));
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private BigDecimal toBd(Object val) {
        if (val == null) return BigDecimal.ZERO;
        return new BigDecimal(String.valueOf(val)).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}

