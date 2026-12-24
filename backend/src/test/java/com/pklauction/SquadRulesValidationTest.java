package com.pklauction;

import com.pklauction.config.SquadRulesConfig;
import com.pklauction.domain.Player;
import com.pklauction.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SquadRulesValidationTest {

    private Player player(String name, String nationality) {
        Player p = new Player();
        p.setPlayerName(name);
        p.setNationality(nationality);
        return p;
    }

    @Test
    void detectsForeignVsIndianPlayersAccurately() {
        assertFalse(SquadRulesConfig.isForeignPlayer(player("Pawan Sehrawat", "India")));
        assertFalse(SquadRulesConfig.isForeignPlayer(player("Arjun Deshwal", " india ")));
        assertTrue(SquadRulesConfig.isForeignPlayer(player("Fazel Atrachali", "Iran")));
        assertTrue(SquadRulesConfig.isForeignPlayer(player("Jang Kun Lee", "South Korea")));
        assertTrue(SquadRulesConfig.isForeignPlayer(player("Chai-Ming Chang", "Chinese Taipei")));
    }

    @Test
    void blocksForeignPlayerBidWhenTeamHasFourForeignPlayers() {
        SquadRulesConfig rules = new SquadRulesConfig();
        Player iranPlayer = player("Fazel Atrachali", "Iran");
        ApiException ex = assertThrows(ApiException.class, () ->
            rules.validateBidOrPurchase("Tamil Thalaivas", 10, 4, iranPlayer)
        );
        assertTrue(ex.getMessage().contains("foreign player limit reached"));
        assertTrue(ex.getMessage().contains("4/4"));
    }

    @Test
    void allowsIndianPlayerBidEvenWhenForeignLimitIsFull() {
        SquadRulesConfig rules = new SquadRulesConfig();
        Player indian = player("Sachin Tanwar", "India");
        assertDoesNotThrow(() -> rules.validateBidOrPurchase("Tamil Thalaivas", 24, 4, indian));
    }

    @Test
    void blocksAnyBidWhenTeamReachesMaxSquadSizeOf25() {
        SquadRulesConfig rules = new SquadRulesConfig();
        Player indian = player("Ashu Malik", "India");
        ApiException ex = assertThrows(ApiException.class, () ->
            rules.validateBidOrPurchase("Patna Pirates", 25, 3, indian)
        );
        assertTrue(ex.getMessage().contains("maximum squad size reached"));
        assertTrue(ex.getMessage().contains("25/25"));
    }

    @Test
    void completionValidationRequires18To25TotalAnd2To4Foreign() {
        SquadRulesConfig rules = new SquadRulesConfig();

        var tooFew = rules.evaluateTeam("U Mumba", 17, 2, 18, 25, 2, 4);
        assertFalse(tooFew.valid());
        assertTrue(tooFew.missingRequirements().stream().anyMatch(m -> m.contains("1 more player")));

        var tooFewForeign = rules.evaluateTeam("Puneri Paltan", 20, 1, 18, 25, 2, 4);
        assertFalse(tooFewForeign.valid());
        assertTrue(tooFewForeign.missingRequirements().stream().anyMatch(m -> m.contains("1 more foreign")));

        var tooManyForeign = rules.evaluateTeam("Bengaluru Bulls", 20, 5, 18, 25, 2, 4);
        assertFalse(tooManyForeign.valid());

        var valid = rules.evaluateTeam("Jaipur Pink Panthers", 21, 3, 18, 25, 2, 4);
        assertTrue(valid.valid());
        assertEquals(18, valid.indianPlayers());
        assertEquals(4, valid.remainingSlots());
        assertTrue(valid.missingRequirements().isEmpty());
    }
}

