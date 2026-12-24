package com.pklauction.config;

import com.pklauction.domain.Player;
import com.pklauction.exception.ApiException;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Uniform configurable PKL team squad restrictions applied to all 12 franchises.
 * Defaults: 18–25 total players, 2–4 foreign players.
 */
@Component
@ConfigurationProperties(prefix = "app.squad-rules")
public class SquadRulesConfig {

    private int minSquadSize = 18;
    private int maxSquadSize = 25;
    private int minForeignPlayers = 2;
    private int maxForeignPlayers = 4;

    public int getMinSquadSize() { return minSquadSize; }
    public void setMinSquadSize(int minSquadSize) { this.minSquadSize = minSquadSize; }
    public int getMaxSquadSize() { return maxSquadSize; }
    public void setMaxSquadSize(int maxSquadSize) { this.maxSquadSize = maxSquadSize; }
    public int getMinForeignPlayers() { return minForeignPlayers; }
    public void setMinForeignPlayers(int minForeignPlayers) { this.minForeignPlayers = minForeignPlayers; }
    public int getMaxForeignPlayers() { return maxForeignPlayers; }
    public void setMaxForeignPlayers(int maxForeignPlayers) { this.maxForeignPlayers = maxForeignPlayers; }

    public static boolean isForeignPlayer(Player player) {
        if (player == null || player.getNationality() == null || player.getNationality().isBlank()) {
            return false;
        }
        return !player.getNationality().trim().equalsIgnoreCase("India");
    }

    public void validateBidOrPurchase(
        String teamName,
        int currentTotalPlayers,
        int currentForeignPlayers,
        Player player,
        int roomMaxSquad,
        int roomMaxForeign
    ) {
        if (currentTotalPlayers >= roomMaxSquad) {
            throw ApiException.conflict(
                teamName + " cannot acquire " + player.getPlayerName() +
                ": maximum squad size reached (" + currentTotalPlayers + "/" + roomMaxSquad + " players)."
            );
        }
        if (isForeignPlayer(player) && currentForeignPlayers >= roomMaxForeign) {
            throw ApiException.conflict(
                teamName + " cannot bid on foreign player " + player.getPlayerName() +
                " (" + player.getNationality() + "): maximum foreign player limit reached (" +
                currentForeignPlayers + "/" + roomMaxForeign + ")."
            );
        }
    }

    public void validateBidOrPurchase(String teamName, int currentTotal, int currentForeign, Player player) {
        validateBidOrPurchase(teamName, currentTotal, currentForeign, player, this.maxSquadSize, this.maxForeignPlayers);
    }

    public SquadValidationResult evaluateTeam(
        String teamName,
        int totalPlayers,
        int foreignPlayers,
        int minSquad,
        int maxSquad,
        int minForeign,
        int maxForeign
    ) {
        List<String> missing = new ArrayList<>();
        if (totalPlayers < minSquad) {
            missing.add("Needs " + (minSquad - totalPlayers) + " more player(s) (minimum " + minSquad + ", has " + totalPlayers + ")");
        }
        if (totalPlayers > maxSquad) {
            missing.add("Exceeds maximum squad size of " + maxSquad + " (has " + totalPlayers + ")");
        }
        if (foreignPlayers < minForeign) {
            missing.add("Needs " + (minForeign - foreignPlayers) + " more foreign player(s) (minimum " + minForeign + ", has " + foreignPlayers + ")");
        }
        if (foreignPlayers > maxForeign) {
            missing.add("Exceeds maximum foreign limit of " + maxForeign + " (has " + foreignPlayers + ")");
        }
        int indianPlayers = Math.max(0, totalPlayers - foreignPlayers);
        return new SquadValidationResult(
            teamName,
            totalPlayers,
            foreignPlayers,
            indianPlayers,
            minSquad,
            maxSquad,
            minForeign,
            maxForeign,
            Math.max(0, maxSquad - totalPlayers),
            missing.isEmpty(),
            missing
        );
    }

    public record SquadValidationResult(
        String teamName,
        int totalPlayers,
        int foreignPlayers,
        int indianPlayers,
        int minSquadSize,
        int maxSquadSize,
        int minForeignPlayers,
        int maxForeignPlayers,
        int remainingSlots,
        boolean valid,
        List<String> missingRequirements
    ) {}
}

