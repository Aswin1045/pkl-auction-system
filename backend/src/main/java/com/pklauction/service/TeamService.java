package com.pklauction.service;

import com.pklauction.config.SquadRulesConfig;
import com.pklauction.domain.Enums;
import com.pklauction.domain.PlayerRating;
import com.pklauction.domain.Team;
import com.pklauction.domain.TeamSquad;
import com.pklauction.dto.TeamDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.PlayerRatingRepository;
import com.pklauction.repository.TeamRepository;
import com.pklauction.repository.TeamSquadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

@Service
public class TeamService {

    private final TeamRepository teamRepo;
    private final TeamSquadRepository squadRepo;
    private final PlayerRatingRepository ratingRepo;
    private final SquadRulesConfig rules;

    public TeamService(
        TeamRepository teamRepo,
        TeamSquadRepository squadRepo,
        PlayerRatingRepository ratingRepo,
        SquadRulesConfig rules
    ) {
        this.teamRepo = teamRepo;
        this.squadRepo = squadRepo;
        this.ratingRepo = ratingRepo;
        this.rules = rules;
    }

    @Transactional(readOnly = true)
    public List<TeamDtos.TeamSummaryDto> listTeams() {
        return teamRepo.findAll().stream()
            .sorted(Comparator.comparing(Team::getTeamName))
            .map(this::toSummaryDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public TeamDtos.TeamDetailDto getTeamDetail(Long teamId) {
        Team team = teamRepo.findById(teamId)
            .orElseThrow(() -> ApiException.notFound("Team not found: " + teamId));
        return new TeamDtos.TeamDetailDto(toSummaryDto(team), getSquad(teamId));
    }

    @Transactional(readOnly = true)
    public List<TeamDtos.SquadMemberDto> getSquad(Long teamId) {
        if (!teamRepo.existsById(teamId)) {
            throw ApiException.notFound("Team not found: " + teamId);
        }
        return squadRepo.findByTeamIdOrderByPurchasePriceDesc(teamId).stream()
            .map(s -> {
                PlayerRating r = ratingRepo.findByPlayerId(s.getPlayer().getId()).orElse(null);
                return new TeamDtos.SquadMemberDto(
                    s.getId(),
                    s.getPlayer().getId(),
                    s.getPlayer().getPlayerName(),
                    s.getPlayer().getProfileImageUrl(),
                    s.getPlayer().getPosition(),
                    s.getPlayer().getNationality(),
                    s.getPurchasePrice(),
                    r != null ? r.getOverallRating() : BigDecimal.ZERO,
                    r != null ? r.getRatingCategory() : "Unrated",
                    s.getAcquisitionMode(),
                    s.getAcquiredAt()
                );
            })
            .toList();
    }

    @Transactional
    public TeamDtos.TeamSummaryDto updateTeam(Long teamId, TeamDtos.UpdateTeamRequest req) {
        Team team = teamRepo.findById(teamId)
            .orElseThrow(() -> ApiException.notFound("Team not found: " + teamId));
        if (req.ownerName() != null && !req.ownerName().isBlank()) team.setOwnerName(req.ownerName().trim());
        if (req.initialPurse() != null) team.setInitialPurse(req.initialPurse());
        if (req.remainingPurse() != null) team.setRemainingPurse(req.remainingPurse());
        if (req.targetRaiders() != null) team.setTargetRaiders(req.targetRaiders());
        if (req.targetDefenders() != null) team.setTargetDefenders(req.targetDefenders());
        if (req.targetAllRounders() != null) team.setTargetAllRounders(req.targetAllRounders());
        if (req.maxSquadSize() != null) team.setMaxSquadSize(req.maxSquadSize());
        if (req.logoUrl() != null) team.setLogoUrl(req.logoUrl());
        return toSummaryDto(teamRepo.save(team));
    }

    public TeamDtos.TeamSummaryDto toSummaryDto(Team team) {
        List<TeamSquad> members = squadRepo.findByTeamIdOrderByPurchasePriceDesc(team.getId());
        int raiders = 0;
        int defenders = 0;
        int allRounders = 0;
        int foreignCount = 0;
        double ratingSum = 0;
        int ratedCount = 0;
        String strongestName = null;
        BigDecimal strongestRating = BigDecimal.ZERO;

        for (TeamSquad ts : members) {
            if (SquadRulesConfig.isForeignPlayer(ts.getPlayer())) {
                foreignCount++;
            }
            switch (ts.getPlayer().getPosition()) {
                case RAIDER -> raiders++;
                case DEFENDER -> defenders++;
                case ALL_ROUNDER -> allRounders++;
            }
            PlayerRating r = ratingRepo.findByPlayerId(ts.getPlayer().getId()).orElse(null);
            if (r != null) {
                ratingSum += r.getOverallRating().doubleValue();
                ratedCount++;
                if (strongestName == null || r.getOverallRating().compareTo(strongestRating) > 0) {
                    strongestName = ts.getPlayer().getPlayerName();
                    strongestRating = r.getOverallRating();
                }
            }
        }

        BigDecimal avgRating = ratedCount == 0
            ? BigDecimal.ZERO
            : BigDecimal.valueOf(ratingSum / ratedCount).setScale(2, RoundingMode.HALF_UP);

        double raiderGap = (double) (team.getTargetRaiders() - raiders) / Math.max(1, team.getTargetRaiders());
        double defenderGap = (double) (team.getTargetDefenders() - defenders) / Math.max(1, team.getTargetDefenders());
        double arGap = (double) (team.getTargetAllRounders() - allRounders) / Math.max(1, team.getTargetAllRounders());

        String weakest = "ALL_ROUNDER";
        if (raiderGap >= defenderGap && raiderGap >= arGap) weakest = "RAIDER";
        else if (defenderGap >= raiderGap && defenderGap >= arGap) weakest = "DEFENDER";

        SquadRulesConfig.SquadValidationResult validation = rules.evaluateTeam(
            team.getTeamName(),
            members.size(),
            foreignCount,
            rules.getMinSquadSize(),
            rules.getMaxSquadSize(),
            rules.getMinForeignPlayers(),
            rules.getMaxForeignPlayers()
        );

        return new TeamDtos.TeamSummaryDto(
            team.getId(),
            team.getTeamName(),
            team.getShortCode(),
            team.getOwnerName(),
            team.getCity(),
            team.getPrimaryColor(),
            team.getAccentColor(),
            team.getLogoUrl(),
            team.getInitialPurse(),
            team.getRemainingPurse(),
            team.getTotalSpending(),
            members.size(),
            validation.minSquadSize(),
            validation.maxSquadSize(),
            validation.remainingSlots(),
            validation.foreignPlayers(),
            validation.indianPlayers(),
            validation.minForeignPlayers(),
            validation.maxForeignPlayers(),
            validation.valid(),
            validation.missingRequirements(),
            raiders,
            defenders,
            allRounders,
            team.getTargetRaiders(),
            team.getTargetDefenders(),
            team.getTargetAllRounders(),
            avgRating,
            strongestName,
            strongestRating,
            weakest
        );
    }
}

