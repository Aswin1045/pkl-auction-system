package com.pklauction.controller;

import com.pklauction.domain.Player;
import com.pklauction.domain.PlayerPrediction;
import com.pklauction.dto.AiDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.PlayerRepository;
import com.pklauction.service.AiEvaluationService;
import com.pklauction.service.MlClientService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ml")
public class MlController {

    private final MlClientService mlClientService;
    private final PlayerRepository playerRepo;
    private final AiEvaluationService aiService;

    public MlController(
        MlClientService mlClientService,
        PlayerRepository playerRepo,
        AiEvaluationService aiService
    ) {
        this.mlClientService = mlClientService;
        this.playerRepo = playerRepo;
        this.aiService = aiService;
    }

    @GetMapping("/model-info")
    public Map<String, Object> getModelInfo() {
        return mlClientService.getModelInfo();
    }

    @PostMapping("/predict-price")
    public Map<String, Object> predictPrice(@RequestBody Map<String, Object> req) {
        Long playerId = extractLong(req.get("playerId"), req.get("player_id"));
        if (playerId != null) {
            Player p = playerRepo.findById(playerId)
                .orElseThrow(() -> ApiException.notFound("Player not found: " + playerId));
            PlayerPrediction pred = mlClientService.refreshAndSavePrediction(p, null, null);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("playerId", p.getId());
            out.put("playerName", p.getPlayerName());
            out.put("predictedPriceLakhs", pred.getPredictedPrice());
            out.put("priceRangeLowLakhs", pred.getPriceRangeLow());
            out.put("priceRangeHighLakhs", pred.getPriceRangeHigh());
            out.put("uncertaintyStdLakhs", pred.getUncertaintyStd());
            out.put("bestModel", pred.getBestModel());
            out.put("predictionMode", pred.getPredictionMode());
            out.put("modelBreakdown", mlClientService.parseMap(pred.getModelBreakdownJson()));
            out.put("featureImportance", mlClientService.parseList(pred.getFeatureImportanceJson()));
            out.put("dataHonestyNotice", pred.getDataHonestyNotice());
            out.put("provenanceLabel", pred.getProvenanceLabel());
            return out;
        }
        Map<String, Object> res = mlClientService.callPredictPrice(req);
        if (res == null) {
            throw ApiException.badRequest("Python ML microservice is currently unavailable for ad-hoc payloads.");
        }
        return res;
    }

    @PostMapping("/predict-performance")
    public Map<String, Object> predictPerformance(@RequestBody Map<String, Object> req) {
        Long playerId = extractLong(req.get("playerId"), req.get("player_id"));
        if (playerId != null) {
            Player p = playerRepo.findById(playerId)
                .orElseThrow(() -> ApiException.notFound("Player not found: " + playerId));
            PlayerPrediction pred = mlClientService.refreshAndSavePrediction(p, null, null);
            return Map.of(
                "playerId", p.getId(),
                "playerName", p.getPlayerName(),
                "expectedRaidPointsPerSeason", pred.getExpectedRaidPointsSeason(),
                "expectedTacklePointsPerSeason", pred.getExpectedTacklePointsSeason(),
                "expectedOverallScore", pred.getExpectedOverallScore(),
                "performanceCategory", pred.getPerformanceCategory() != null ? pred.getPerformanceCategory() : "Good",
                "provenanceLabel", pred.getProvenanceLabel()
            );
        }
        Map<String, Object> res = mlClientService.callPredictPerformance(req);
        if (res == null) {
            throw ApiException.badRequest("Python ML microservice is currently unavailable for ad-hoc payloads.");
        }
        return res;
    }

    @PostMapping("/recommend-players")
    public AiDtos.TeamRecommendationsResponse recommendPlayers(@RequestBody Map<String, Object> req) {
        Long teamId = extractLong(req.get("teamId"), req.get("team_id"));
        if (teamId == null) {
            throw ApiException.badRequest("teamId is required.");
        }
        int topK = req.get("topK") != null ? Integer.parseInt(String.valueOf(req.get("topK"))) : 10;
        return aiService.recommendPlayersForTeam(teamId, Math.max(1, Math.min(30, topK)));
    }

    @PostMapping("/refresh-all")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> refreshAllPredictions() {
        List<Player> players = playerRepo.findAll();
        for (Player p : players) {
            mlClientService.refreshAndSavePrediction(p, null, null);
        }
        return Map.of("refreshedPlayers", players.size(), "status", "COMPLETED");
    }

    private Long extractLong(Object a, Object b) {
        Object val = a != null ? a : b;
        if (val == null) return null;
        try {
            return Long.valueOf(String.valueOf(val));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

