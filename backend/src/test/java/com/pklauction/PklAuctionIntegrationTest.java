package com.pklauction;

import com.pklauction.dto.AiDtos;
import com.pklauction.dto.AuctionDtos;
import com.pklauction.dto.AuthDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.service.AiEvaluationService;
import com.pklauction.service.AuctionService;
import com.pklauction.service.AuthService;
import com.pklauction.service.PlayerService;
import com.pklauction.service.RatingService;
import com.pklauction.service.TeamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PklAuctionIntegrationTest {

    @Autowired private PlayerService playerService;
    @Autowired private RatingService ratingService;
    @Autowired private TeamService teamService;
    @Autowired private AuctionService auctionService;
    @Autowired private AiEvaluationService aiService;
    @Autowired private AuthService authService;

    @Test
    void seedAndRatingsAreAccurateAndTransparent() {
        var teams = teamService.listTeams();
        assertEquals(12, teams.size(), "All 12 PKL franchises must be seeded");

        var players = playerService.listPlayers(null, null, null, "rating", "desc");
        assertTrue(players.size() >= 24, "Curated 24 players should be seeded");

        var pawan = players.stream()
            .filter(p -> p.playerName().equals("Pawan Sehrawat"))
            .findFirst().orElseThrow();
        assertNotNull(pawan.rating());
        assertTrue(pawan.rating().overallRating().doubleValue() > 75.0);
        assertTrue(pawan.rating().calculationBreakdown().contains("Formula"));
        assertNotNull(pawan.prediction());
        assertEquals("AI_PREDICTED", pawan.prediction().provenanceLabel());

        var config = ratingService.getConfigDto();
        assertEquals(0, config.raiderRaidSrWeight().compareTo(BigDecimal.valueOf(30.00)));
    }

    @Test
    void adminLoginIssuesValidJwt() {
        AuthDtos.AuthResponse resp = authService.login(new AuthDtos.LoginRequest("admin@pklauction.ai", "Admin@123"));
        assertNotNull(resp.token());
        assertTrue(resp.roles().contains("ROLE_ADMIN"));
    }

    @Test
    void liveBiddingEnforcesRulesAndHighestValidBidWins() {
        var auctions = auctionService.listAuctions();
        assertFalse(auctions.isEmpty());
        var auction = auctions.get(0);
        var currentLot = auction.currentLot();
        assertNotNull(currentLot, "Started demo auction should have a live lot");

        var teams = teamService.listTeams();
        var teamA = teams.get(0);
        var teamB = teams.get(1);
        BigDecimal teamBBefore = teamB.remainingPurse();

        // Evaluate AI suitability separately (does not change real auction winner)
        AiDtos.TeamSuitabilityResponse suit = aiService.evaluateTeamSuitability(currentLot.player().id());
        assertEquals("AI_RECOMMENDATION", suit.mode());
        assertEquals(12, suit.rankings().size());

        // Reject bid below base price
        assertThrows(ApiException.class, () ->
            auctionService.placeBid(new AuctionDtos.PlaceBidRequest(
                auction.id(), currentLot.id(), teamA.id(), BigDecimal.valueOf(5)
            ), "admin@pklauction.ai")
        );

        // Team A valid opening bid at base price
        BigDecimal bid1 = currentLot.basePrice();
        auctionService.placeBid(new AuctionDtos.PlaceBidRequest(
            auction.id(), currentLot.id(), teamA.id(), bid1
        ), "admin@pklauction.ai");

        // Reject bid exceeding purse
        assertThrows(ApiException.class, () ->
            auctionService.placeBid(new AuctionDtos.PlaceBidRequest(
                auction.id(), currentLot.id(), teamB.id(), BigDecimal.valueOf(9999)
            ), "admin@pklauction.ai")
        );

        // Team B higher valid bid
        BigDecimal bid2 = bid1.add(auction.bidIncrement()).add(BigDecimal.valueOf(10));
        auctionService.placeBid(new AuctionDtos.PlaceBidRequest(
            auction.id(), currentLot.id(), teamB.id(), bid2
        ), "admin@pklauction.ai");

        // Declare sold -> Team B MUST win strictly because it placed highest valid bid
        var afterSold = auctionService.declareSold(auction.id());
        var latestResult = afterSold.results().get(0);
        assertEquals(teamB.id(), latestResult.winningTeamId());
        assertEquals(0, bid2.compareTo(latestResult.finalPrice()));
        assertEquals("REAL_AUCTION", latestResult.decisionMode().name());

        // Verify purse deduction & squad assignment
        var teamBAfter = teamService.getTeamDetail(teamB.id());
        assertEquals(0, teamBBefore.subtract(bid2).compareTo(teamBAfter.team().remainingPurse()));
        assertTrue(teamBAfter.squad().stream().anyMatch(m -> m.playerId().equals(currentLot.player().id())));

        // Verify cannot sell again with no live lot
        assertThrows(ApiException.class, () -> auctionService.declareSold(auction.id()));

        // Move to next player and declare unsold
        var nextState = auctionService.nextPlayer(auction.id());
        assertNotNull(nextState.currentLot());
        assertNotEquals(currentLot.player().id(), nextState.currentLot().player().id());
        var unsoldState = auctionService.declareUnsold(auction.id());
        assertEquals("UNSOLD", unsoldState.results().get(0).outcome().name());
    }
}

