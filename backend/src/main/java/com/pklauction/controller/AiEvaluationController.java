package com.pklauction.controller;

import com.pklauction.dto.AiDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.service.AiEvaluationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiEvaluationController {

    private final AiEvaluationService aiService;

    public AiEvaluationController(AiEvaluationService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/team-suitability")
    public AiDtos.TeamSuitabilityResponse getTeamSuitability(@RequestParam Long playerId) {
        return aiService.evaluateTeamSuitability(playerId);
    }

    @PostMapping("/team-suitability")
    public AiDtos.TeamSuitabilityResponse postTeamSuitability(@RequestBody Map<String, Object> body) {
        Long playerId = extractLong(body.get("playerId"));
        if (playerId == null) throw ApiException.badRequest("playerId is required.");
        return aiService.evaluateTeamSuitability(playerId);
    }

    @GetMapping("/recommendation")
    public AiDtos.TeamRecommendationsResponse getRecommendations(
        @RequestParam Long teamId,
        @RequestParam(defaultValue = "10") int topK
    ) {
        return aiService.recommendPlayersForTeam(teamId, Math.max(1, Math.min(30, topK)));
    }

    @PostMapping("/recommendation")
    public AiDtos.TeamRecommendationsResponse postRecommendations(@RequestBody Map<String, Object> body) {
        Long teamId = extractLong(body.get("teamId"));
        if (teamId == null) throw ApiException.badRequest("teamId is required.");
        int topK = body.get("topK") != null ? Integer.parseInt(String.valueOf(body.get("topK"))) : 10;
        return aiService.recommendPlayersForTeam(teamId, Math.max(1, Math.min(30, topK)));
    }

    @PostMapping("/draft-assignment")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> draftAssignment(@RequestBody AiDtos.DraftAssignmentRequest req) {
        return aiService.executeAiDraftAssignment(req);
    }

    private Long extractLong(Object v) {
        if (v == null) return null;
        try {
            return Long.valueOf(String.valueOf(v));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

