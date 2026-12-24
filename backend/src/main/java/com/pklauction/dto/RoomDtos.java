package com.pklauction.dto;

import com.pklauction.domain.Enums;
import com.pklauction.domain.GameRoom;
import com.pklauction.domain.RoomChatMessage;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class RoomDtos {
    private RoomDtos() {}

    public record CreateRoomRequest(
        String roomName,
        @NotNull GameRoom.GameMode gameMode,
        GameRoom.Privacy privacy,
        @Min(1) @Max(12) Integer maxParticipants,
        @Min(2) @Max(12) Integer numTeams,
        @DecimalMin("50.0") BigDecimal initialPurse,
        String seasonPreset,
        Long hostTeamId,
        String hostDisplayName,
        String auctionType,
        @DecimalMin("1.0") BigDecimal minBidIncrement,
        @Min(10) @Max(180) Integer timerSeconds,
        @Min(3) @Max(25) Integer maxSquadSize,
        String playerPoolType,
        Boolean sharedTeamMode,
        Boolean autoProgress,
        Boolean chatEnabled
    ) {}

    public record JoinRoomRequest(
        String displayName,
        Long teamId
    ) {}

    public record EvaluatedPlayerDto(
        Long playerId,
        String playerName,
        String profileImageUrl,
        Enums.Position position,
        BigDecimal purchasePrice,
        BigDecimal overallRating,
        BigDecimal raidRating,
        BigDecimal defenseRating,
        BigDecimal consistencyRating,
        BigDecimal valueScore
    ) {}

    public record TeamEvaluationDto(
        int rank,
        Long teamId,
        String teamName,
        String shortCode,
        String primaryColor,
        String accentColor,
        String controllerName,
        BigDecimal overallTeamRating,
        BigDecimal raiderRating,
        BigDecimal defenderRating,
        BigDecimal allRounderRating,
        BigDecimal squadBalanceScore,
        BigDecimal budgetEfficiencyScore,
        BigDecimal consistencyScore,
        BigDecimal averagePlayerRating,
        BigDecimal initialPurse,
        BigDecimal remainingPurse,
        BigDecimal totalSpending,
        int playersPurchased,
        int raidersCount,
        int defendersCount,
        int allRoundersCount,
        boolean squadComplete,
        String completenessNote,
        EvaluatedPlayerDto strongestPlayer,
        EvaluatedPlayerDto bestValuePurchase,
        EvaluatedPlayerDto strongestRaider,
        EvaluatedPlayerDto strongestDefender,
        List<EvaluatedPlayerDto> squad,
        String explanation
    ) {}

    public record RoomEvaluationResponse(
        String roomCode,
        String roomName,
        GameRoom.RoomStatus roomStatus,
        BigDecimal initialPurse,
        java.util.Map<String, Double> weightsUsed,
        TeamEvaluationDto winnerTeam,
        TeamEvaluationDto runnerUpTeam,
        TeamEvaluationDto thirdPlaceTeam,
        List<TeamEvaluationDto> rankings,
        EvaluatedPlayerDto strongestRaiderOverall,
        EvaluatedPlayerDto strongestDefenderOverall,
        EvaluatedPlayerDto bestValuePurchaseOverall,
        String headlineExplanation,
        String disclaimer
    ) {}

    public record AuthRoomSessionResponse(
        RoomStateDto room,
        String token,
        Long userId,
        String displayName
    ) {}

    public record SelectTeamRequest(
        @NotNull Long teamId
    ) {}

    public record ToggleReadyRequest(
        @NotNull Boolean ready
    ) {}

    public record RoomBidRequest(
        @NotNull Long auctionPlayerId,
        @NotNull Long teamId,
        @NotNull @DecimalMin("1.0") BigDecimal amount
    ) {}

    public record ChatMessageRequest(
        @NotBlank @Size(min = 1, max = 300) String content
    ) {}

    public record RoomPreviewDto(
        String roomCode,
        String roomName,
        String hostName,
        GameRoom.GameMode gameMode,
        GameRoom.Privacy privacy,
        GameRoom.RoomStatus status,
        int participantCount,
        int maxParticipants,
        int availableSlots,
        int numTeams,
        BigDecimal initialPurse,
        BigDecimal minBidIncrement,
        Integer timerSeconds,
        String playerPoolType,
        boolean sharedTeamMode,
        List<String> selectedTeamNames,
        Instant createdAt
    ) {}

    public record ParticipantDto(
        Long id,
        Long userId,
        String displayName,
        Long teamId,
        String teamName,
        String teamShortCode,
        String teamPrimaryColor,
        boolean ready,
        boolean connected,
        boolean host,
        Instant joinedAt,
        Instant lastSeenAt
    ) {}

    public record RoomSquadPlayerDto(
        Long playerId,
        String playerName,
        String profileImageUrl,
        Enums.Position position,
        BigDecimal purchasePrice,
        BigDecimal overallRating,
        String acquiredBy
    ) {}

    public record RoomTeamDto(
        Long teamId,
        String teamName,
        String shortCode,
        String primaryColor,
        String accentColor,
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
        BigDecimal averageSquadRating,
        String controllerName,
        Long controllerUserId,
        List<RoomSquadPlayerDto> players
    ) {}

    public record ChatMessageDto(
        Long id,
        Long senderUserId,
        String senderName,
        RoomChatMessage.MessageType messageType,
        String content,
        Instant createdAt
    ) {}

    public record RoomStateDto(
        Long id,
        String roomCode,
        String roomName,
        String invitePath,
        GameRoom.GameMode gameMode,
        GameRoom.Privacy privacy,
        GameRoom.RoomStatus status,
        Long hostUserId,
        String hostName,
        Long auctionId,
        int maxParticipants,
        int numTeams,
        BigDecimal initialPurse,
        String auctionType,
        BigDecimal minBidIncrement,
        Integer timerSeconds,
        Integer minSquadSize,
        Integer maxSquadSize,
        Integer minForeignPlayers,
        Integer maxForeignPlayers,
        String playerPoolType,
        boolean sharedTeamMode,
        boolean autoProgress,
        boolean chatEnabled,
        int totalLots,
        int soldCount,
        int unsoldCount,
        int queuedCount,
        AuctionDtos.AuctionPlayerLotDto currentLot,
        List<ParticipantDto> participants,
        List<RoomTeamDto> teams,
        List<AuctionDtos.BidDto> recentBids,
        List<AuctionDtos.AuctionResultDto> results,
        List<ChatMessageDto> chatMessages,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record RoomEventMessage(
        String eventType,
        String roomCode,
        String message,
        Object payload,
        Instant timestamp
    ) {}
}

