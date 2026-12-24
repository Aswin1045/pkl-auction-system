package com.pklauction.dto;

import com.pklauction.domain.Enums;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class PlayerDtos {
    private PlayerDtos() {}

    public record PlayerStatsDto(
        Long id,
        String season,
        Integer matchesPlayed,
        Integer totalRaidPoints,
        Integer totalTacklePoints,
        Integer successfulRaids,
        Integer unsuccessfulRaids,
        Integer successfulTackles,
        Integer superRaids,
        Integer superTackles,
        BigDecimal raidSuccessRate,
        BigDecimal tackleSuccessRate,
        BigDecimal averageRaidPoints,
        BigDecimal averageTacklePoints,
        BigDecimal consistencyInput,
        Enums.DataSource dataSource,
        Instant updatedAt
    ) {}

    public record PlayerRatingDto(
        Long playerId,
        BigDecimal overallRating,
        BigDecimal raidRating,
        BigDecimal defenseRating,
        BigDecimal consistencyRating,
        BigDecimal matchParticipationScore,
        String ratingCategory,
        String fitnessIndicator,
        String calculationBreakdown,
        Enums.DataSource dataSource,
        Instant calculatedAt
    ) {}

    public record PlayerPredictionDto(
        Long playerId,
        BigDecimal predictedPrice,
        BigDecimal priceRangeLow,
        BigDecimal priceRangeHigh,
        BigDecimal uncertaintyStd,
        String bestModel,
        String predictionMode,
        Map<String, Object> modelBreakdown,
        List<Map<String, Object>> featureImportance,
        BigDecimal expectedRaidPointsSeason,
        BigDecimal expectedTacklePointsSeason,
        BigDecimal expectedOverallScore,
        String performanceCategory,
        String dataHonestyNotice,
        String provenanceLabel,
        Instant updatedAt
    ) {}

    public record PlayerSummaryDto(
        Long id,
        String playerKey,
        String playerName,
        String profileImageUrl,
        String imageSourceNote,
        Integer age,
        String nationality,
        String nationalityType,
        Enums.Position position,
        String category,
        String previousTeam,
        BigDecimal basePrice,
        BigDecimal historicalAuctionPrice,
        boolean hasVerifiedAuctionPrice,
        Enums.DataSource dataSource,
        Enums.PlayerStatus status,
        String strengths,
        String weaknesses,
        String notes,
        String profileSourceUrl,
        String activeSeason,
        String rosterStatus,
        boolean statsVerified,
        PlayerStatsDto latestStats,
        PlayerRatingDto rating,
        PlayerPredictionDto prediction,
        String currentTeamName
    ) {}

    public record CreateOrUpdatePlayerRequest(
        @NotBlank String playerName,
        String profileImageUrl,
        String imageSourceNote,
        @Min(16) @Max(45) Integer age,
        @NotBlank String nationality,
        @NotNull Enums.Position position,
        String category,
        String previousTeam,
        @NotNull @DecimalMin("1.0") BigDecimal basePrice,
        BigDecimal historicalAuctionPrice,
        Boolean hasVerifiedAuctionPrice,
        Enums.DataSource dataSource,
        String strengths,
        String weaknesses,
        String notes
    ) {}

    public record UpdateStatsRequest(
        String season,
        @NotNull @Min(0) Integer matchesPlayed,
        @NotNull @Min(0) Integer totalRaidPoints,
        @NotNull @Min(0) Integer totalTacklePoints,
        @NotNull @Min(0) Integer successfulRaids,
        @NotNull @Min(0) Integer unsuccessfulRaids,
        @NotNull @Min(0) Integer successfulTackles,
        @NotNull @Min(0) Integer superRaids,
        @NotNull @Min(0) Integer superTackles,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal raidSuccessRate,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal tackleSuccessRate,
        @NotNull @DecimalMin("0") BigDecimal averageRaidPoints,
        @NotNull @DecimalMin("0") BigDecimal averageTacklePoints,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal consistencyInput,
        Enums.DataSource dataSource
    ) {}

    public record RatingConfigDto(
        BigDecimal raiderRaidSrWeight,
        BigDecimal raiderAvgRaidWeight,
        BigDecimal raiderTotalRaidWeight,
        BigDecimal raiderConsistencyWeight,
        BigDecimal raiderMatchesWeight,
        BigDecimal defenderTackleSrWeight,
        BigDecimal defenderAvgTackleWeight,
        BigDecimal defenderTotalTackleWeight,
        BigDecimal defenderConsistencyWeight,
        BigDecimal defenderMatchesWeight,
        BigDecimal allrounderRaidWeight,
        BigDecimal allrounderDefenseWeight,
        BigDecimal allrounderConsistencyWeight,
        BigDecimal allrounderMatchesWeight,
        Instant updatedAt
    ) {}
}

