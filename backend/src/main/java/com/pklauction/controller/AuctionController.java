package com.pklauction.controller;

import com.pklauction.domain.Enums;
import com.pklauction.dto.AuctionDtos;
import com.pklauction.service.AuctionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @GetMapping("/auctions")
    public List<AuctionDtos.AuctionStateDto> listAuctions() {
        return auctionService.listAuctions();
    }

    @GetMapping("/auctions/results")
    public List<AuctionDtos.AuctionResultDto> allResults() {
        return auctionService.getAllResults();
    }

    @GetMapping("/auctions/{id}")
    public AuctionDtos.AuctionStateDto getAuction(@PathVariable Long id) {
        return auctionService.getAuctionState(id);
    }

    @PostMapping("/auctions")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionDtos.AuctionStateDto createAuction(@Valid @RequestBody AuctionDtos.CreateAuctionRequest req) {
        return auctionService.createAuction(req);
    }

    @PostMapping("/auctions/{id}/start")
    @PreAuthorize("hasRole('ADMIN')")
    public AuctionDtos.AuctionStateDto startAuction(@PathVariable Long id) {
        return auctionService.startAuction(id);
    }

    @PutMapping("/auctions/{id}/config")
    @PreAuthorize("hasRole('ADMIN')")
    public AuctionDtos.AuctionStateDto updateConfig(
        @PathVariable Long id,
        @RequestBody Map<String, Object> body
    ) {
        Boolean draft = body.get("aiDraftModeEnabled") != null
            ? Boolean.valueOf(String.valueOf(body.get("aiDraftModeEnabled"))) : null;
        Enums.AuctionStatus status = body.get("status") != null
            ? Enums.AuctionStatus.valueOf(String.valueOf(body.get("status")).toUpperCase()) : null;
        return auctionService.pauseOrToggleDraft(id, draft, status);
    }

    @PostMapping("/auctions/{id}/next-player")
    @PreAuthorize("hasRole('ADMIN')")
    public AuctionDtos.AuctionStateDto nextPlayer(@PathVariable Long id) {
        return auctionService.nextPlayer(id);
    }

    @PostMapping("/auctions/{id}/sell")
    @PreAuthorize("hasRole('ADMIN')")
    public AuctionDtos.AuctionStateDto sellCurrentPlayer(@PathVariable Long id) {
        return auctionService.declareSold(id);
    }

    @PostMapping("/auctions/{id}/unsold")
    @PreAuthorize("hasRole('ADMIN')")
    public AuctionDtos.AuctionStateDto unsoldCurrentPlayer(@PathVariable Long id) {
        return auctionService.declareUnsold(id);
    }

    @PutMapping("/auctions/{id}/timer")
    @PreAuthorize("hasRole('ADMIN')")
    public AuctionDtos.AuctionStateDto updateTimer(
        @PathVariable Long id,
        @RequestBody Map<String, Object> body
    ) {
        int seconds = Integer.parseInt(String.valueOf(body.get("timerSeconds")));
        return auctionService.updateTimer(id, seconds);
    }

    @PostMapping("/auctions/{id}/reset-timer")
    @PreAuthorize("hasRole('ADMIN')")
    public AuctionDtos.AuctionStateDto resetTimer(@PathVariable Long id) {
        return auctionService.resetLotTimer(id);
    }

    @PostMapping("/bids")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEAM_OWNER')")
    public AuctionDtos.AuctionStateDto placeBid(
        @Valid @RequestBody AuctionDtos.PlaceBidRequest req,
        Authentication auth
    ) {
        return auctionService.placeBid(req, auth != null ? auth.getName() : null);
    }
}

