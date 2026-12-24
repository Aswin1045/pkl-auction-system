package com.pklauction.controller;

import com.pklauction.domain.Enums;
import com.pklauction.dto.PlayerDtos;
import com.pklauction.service.PlayerService;
import com.pklauction.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

    private final PlayerService playerService;
    private final RatingService ratingService;

    public PlayerController(PlayerService playerService, RatingService ratingService) {
        this.playerService = playerService;
        this.ratingService = ratingService;
    }

    @GetMapping
    public List<PlayerDtos.PlayerSummaryDto> listPlayers(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Enums.Position position,
        @RequestParam(required = false) Enums.PlayerStatus status,
        @RequestParam(required = false) String season,
        @RequestParam(required = false) String team,
        @RequestParam(defaultValue = "rating") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return playerService.listPlayers(search, position, status, season, team, sortBy, sortDir);
    }

    @GetMapping("/{id}")
    public PlayerDtos.PlayerSummaryDto getPlayer(@PathVariable Long id) {
        return playerService.getPlayer(id);
    }

    @GetMapping("/{id}/statistics")
    public List<PlayerDtos.PlayerStatsDto> getStats(@PathVariable Long id) {
        return playerService.getPlayerStatistics(id);
    }

    @GetMapping("/{id}/rating")
    public PlayerDtos.PlayerRatingDto getRating(@PathVariable Long id) {
        return ratingService.getPlayerRating(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PlayerDtos.PlayerSummaryDto createPlayer(@Valid @RequestBody PlayerDtos.CreateOrUpdatePlayerRequest req) {
        return playerService.createPlayer(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public PlayerDtos.PlayerSummaryDto updatePlayer(
        @PathVariable Long id,
        @Valid @RequestBody PlayerDtos.CreateOrUpdatePlayerRequest req
    ) {
        return playerService.updatePlayer(id, req);
    }

    @PutMapping("/{id}/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    public PlayerDtos.PlayerSummaryDto updateStats(
        @PathVariable Long id,
        @Valid @RequestBody PlayerDtos.UpdateStatsRequest req
    ) {
        return playerService.updateStatistics(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlayer(@PathVariable Long id) {
        playerService.deletePlayer(id);
    }
}

