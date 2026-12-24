package com.pklauction.dto;

import com.pklauction.domain.Enums;
import java.math.BigDecimal;
import java.util.List;

public final class AiDtos {
    private AiDtos() {}

    public record TeamSuitabilityItem(
        Long teamId,
        String teamName,
        String shortCode,
        String primaryColor,
        String accentColor,
        BigDecimal remainingPurse,
        BigDecimal suitabilityScore,
        String budgetFit,
        String positionNeed,
        String squadBalanceFit,
        boolean eligible,
        String explanation,
        String provenanceLabel
    ) {}

    public record TeamSuitabilityResponse(
        Long playerId,
        String playerName,
        Enums.Position position,
        BigDecimal estimatedPrice,
        TeamSuitabilityItem recommendedTeam,
        List<TeamSuitabilityItem> rankings,
        String mode,
        String disclaimer
    ) {}

    public record PlayerRecommendationItem(
        Long playerId,
        String playerName,
        String profileImageUrl,
        Enums.Position position,
        BigDecimal overallRating,
        BigDecimal estimatedPrice,
        BigDecimal recommendationScore,
        String budgetFit,
        String positionNeed,
        String explanation,
        String provenanceLabel
    ) {}

    public record TeamRecommendationsResponse(
        Long teamId,
        String teamName,
        BigDecimal remainingPurse,
        List<PlayerRecommendationItem> recommendations,
        String disclaimer
    ) {}

    public record DraftAssignmentRequest(
        Long auctionId,
        Long playerId
    ) {}
}

