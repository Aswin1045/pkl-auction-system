package com.pklauction.dto;

import com.pklauction.domain.Enums;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AuctionDtos {
    private AuctionDtos() {}

    public record CreateAuctionRequest(
        @NotBlank String title,
        String season,
        @NotNull @DecimalMin("1.0") BigDecimal bidIncrement,
        @NotNull @Min(10) Integer timerSeconds,
        Boolean aiDraftModeEnabled,
        List<Long> playerIds
    ) {}

    public record PlaceBidRequest(
        @NotNull Long auctionId,
        @NotNull Long auctionPlayerId,
        @NotNull Long teamId,
        @NotNull @DecimalMin("1.0") BigDecimal amount
    ) {}

    public record BidDto(
        Long id,
        Long auctionId,
        Long auctionPlayerId,
        Long playerId,
        String playerName,
        Long teamId,
        String teamName,
        String teamShortCode,
        BigDecimal amount,
        Instant placedAt
    ) {}

    public record AuctionPlayerLotDto(
        Long id,
        Long auctionId,
        Integer lotOrder,
        Enums.LotStatus status,
        BigDecimal basePrice,
        BigDecimal currentBid,
        Long highestTeamId,
        String highestTeamName,
        String highestTeamShortCode,
        Instant lotEndsAt,
        PlayerDtos.PlayerSummaryDto player
    ) {}

    public record AuctionResultDto(
        Long id,
        Long auctionId,
        String auctionTitle,
        Long playerId,
        String playerName,
        String profileImageUrl,
        Enums.Position position,
        Long winningTeamId,
        String winningTeamName,
        String winningTeamShortCode,
        BigDecimal finalPrice,
        Enums.AuctionOutcome outcome,
        Enums.DecisionMode decisionMode,
        String notes,
        Instant decidedAt
    ) {}

    public record AuctionStateDto(
        Long id,
        String title,
        String season,
        Enums.AuctionStatus status,
        BigDecimal bidIncrement,
        Integer timerSeconds,
        boolean aiDraftModeEnabled,
        Instant startedAt,
        Instant endedAt,
        int totalLots,
        int soldCount,
        int unsoldCount,
        int queuedCount,
        AuctionPlayerLotDto currentLot,
        List<AuctionPlayerLotDto> lots,
        List<BidDto> recentBids,
        List<TeamDtos.TeamSummaryDto> teams,
        List<AuctionResultDto> results
    ) {}

    public record AuctionEventMessage(
        String eventType,
        Long auctionId,
        String message,
        Object payload,
        Instant timestamp
    ) {}
}

