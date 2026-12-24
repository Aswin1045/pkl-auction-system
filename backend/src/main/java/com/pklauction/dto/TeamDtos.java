package com.pklauction.dto;

import com.pklauction.domain.Enums;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class TeamDtos {
    private TeamDtos() {}

    public record SquadMemberDto(
        Long squadId,
        Long playerId,
        String playerName,
        String profileImageUrl,
        Enums.Position position,
        String nationality,
        BigDecimal purchasePrice,
        BigDecimal overallRating,
        String ratingCategory,
        Enums.DecisionMode acquisitionMode,
        Instant acquiredAt
    ) {}

    public record TeamSummaryDto(
        Long id,
        String teamName,
        String shortCode,
        String ownerName,
        String city,
        String primaryColor,
        String accentColor,
        String logoUrl,
        BigDecimal initialPurse,
        BigDecimal remainingPurse,
        BigDecimal totalSpending,
        int squadSize,
        int minSquadSize,
        int maxSquadSize,
        int remainingSlots,
        int foreignPlayersCount,
        int indianPlayersCount,
        int minForeignPlayers,
        int maxForeignPlayers,
        boolean squadRuleValid,
        List<String> missingRequirements,
        int raidersCount,
        int defendersCount,
        int allRoundersCount,
        int targetRaiders,
        int targetDefenders,
        int targetAllRounders,
        BigDecimal averageSquadRating,
        String strongestPlayerName,
        BigDecimal strongestPlayerRating,
        String weakestPosition
    ) {}

    public record TeamDetailDto(
        TeamSummaryDto team,
        List<SquadMemberDto> squad
    ) {}

    public record UpdateTeamRequest(
        String ownerName,
        BigDecimal initialPurse,
        BigDecimal remainingPurse,
        Integer targetRaiders,
        Integer targetDefenders,
        Integer targetAllRounders,
        Integer maxSquadSize,
        String logoUrl
    ) {}
}

