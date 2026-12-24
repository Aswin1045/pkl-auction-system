package com.pklauction.controller;

import com.pklauction.dto.PlayerDtos;
import com.pklauction.service.RatingService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @GetMapping("/player/{id}")
    public PlayerDtos.PlayerRatingDto getPlayerRating(@PathVariable Long id) {
        return ratingService.getPlayerRating(id);
    }

    @GetMapping("/config")
    public PlayerDtos.RatingConfigDto getConfig() {
        return ratingService.getConfigDto();
    }

    @PutMapping("/config")
    @PreAuthorize("hasRole('ADMIN')")
    public PlayerDtos.RatingConfigDto updateConfig(@RequestBody PlayerDtos.RatingConfigDto dto) {
        return ratingService.updateConfig(dto);
    }

    @PostMapping("/recalculate")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> recalculateAll() {
        int count = ratingService.recalculateAll();
        return Map.of("recalculatedPlayers", count, "status", "COMPLETED");
    }
}

