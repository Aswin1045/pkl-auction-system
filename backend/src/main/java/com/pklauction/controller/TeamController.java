package com.pklauction.controller;

import com.pklauction.dto.TeamDtos;
import com.pklauction.service.TeamService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService teamService;
    private final com.pklauction.config.SquadRulesConfig squadRules;

    public TeamController(TeamService teamService, com.pklauction.config.SquadRulesConfig squadRules) {
        this.teamService = teamService;
        this.squadRules = squadRules;
    }

    @GetMapping("/squad-rules")
    public java.util.Map<String, Object> getSquadRules() {
        return java.util.Map.of(
            "minSquadSize", squadRules.getMinSquadSize(),
            "maxSquadSize", squadRules.getMaxSquadSize(),
            "minForeignPlayers", squadRules.getMinForeignPlayers(),
            "maxForeignPlayers", squadRules.getMaxForeignPlayers()
        );
    }

    @GetMapping("/squad-validation")
    public List<com.pklauction.config.SquadRulesConfig.SquadValidationResult> validateAllTeams() {
        return teamService.listTeams().stream()
            .map(t -> squadRules.evaluateTeam(
                t.teamName(),
                t.squadSize(),
                t.foreignPlayersCount(),
                t.minSquadSize(),
                t.maxSquadSize(),
                t.minForeignPlayers(),
                t.maxForeignPlayers()
            )).toList();
    }

    @GetMapping
    public List<TeamDtos.TeamSummaryDto> listTeams() {
        return teamService.listTeams();
    }

    @GetMapping("/{id}")
    public TeamDtos.TeamDetailDto getTeam(@PathVariable Long id) {
        return teamService.getTeamDetail(id);
    }

    @GetMapping("/{id}/squad")
    public List<TeamDtos.SquadMemberDto> getSquad(@PathVariable Long id) {
        return teamService.getSquad(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TeamDtos.TeamSummaryDto updateTeam(
        @PathVariable Long id,
        @RequestBody TeamDtos.UpdateTeamRequest req
    ) {
        return teamService.updateTeam(id, req);
    }
}

