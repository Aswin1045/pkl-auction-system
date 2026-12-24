package com.pklauction.service;

import com.pklauction.domain.*;
import com.pklauction.dto.RoomDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Transparent post-auction AI Team Evaluation engine.
 * Ranks all participating PKL teams out of 100 using configurable weights:
 *   - Overall Player Quality: 35%
 *   - Raider Strength:        20%
 *   - Defender Strength:      20%
 *   - Squad Balance:          15%
 *   - Budget Efficiency:      10%
 * Never awards the #1 spot solely for highest spending or squad count.
 */
@Service
public class TeamEvaluationService {

    public static final double DEFAULT_QUALITY_W = 0.35;
    public static final double DEFAULT_RAIDER_W = 0.20;
    public static final double DEFAULT_DEFENDER_W = 0.20;
    public static final double DEFAULT_BALANCE_W = 0.15;
    public static final double DEFAULT_BUDGET_W = 0.10;
    public static final int MIN_COMPLETE_SQUAD = 7;

    private final GameRoomRepository roomRepo;
    private final RoomTeamStateRepository teamStateRepo;
    private final RoomSquadEntryRepository squadEntryRepo;
    private final RoomParticipantRepository participantRepo;
    private final PlayerRatingRepository ratingRepo;

    public TeamEvaluationService(
        GameRoomRepository roomRepo,
        RoomTeamStateRepository teamStateRepo,
        RoomSquadEntryRepository squadEntryRepo,
        RoomParticipantRepository participantRepo,
        PlayerRatingRepository ratingRepo
    ) {
        this.roomRepo = roomRepo;
        this.teamStateRepo = teamStateRepo;
        this.squadEntryRepo = squadEntryRepo;
        this.participantRepo = participantRepo;
        this.ratingRepo = ratingRepo;
    }

    @Transactional(readOnly = true)
    public RoomDtos.RoomEvaluationResponse evaluateRoom(
        String roomCode,
        Double qualityWeight,
        Double raiderWeight,
        Double defenderWeight,
        Double balanceWeight,
        Double budgetWeight
    ) {
        GameRoom room = roomRepo.findByRoomCodeIgnoreCase(roomCode.trim())
            .orElseThrow(() -> ApiException.notFound("Room not found: " + roomCode));

        double qw = qualityWeight != null ? qualityWeight : DEFAULT_QUALITY_W;
        double rw = raiderWeight != null ? raiderWeight : DEFAULT_RAIDER_W;
        double dw = defenderWeight != null ? defenderWeight : DEFAULT_DEFENDER_W;
        double bw = balanceWeight != null ? balanceWeight : DEFAULT_BALANCE_W;
        double ew = budgetWeight != null ? budgetWeight : DEFAULT_BUDGET_W;
        double sumW = qw + rw + dw + bw + ew;
        if (sumW <= 0) {
            qw = DEFAULT_QUALITY_W; rw = DEFAULT_RAIDER_W; dw = DEFAULT_DEFENDER_W;
            bw = DEFAULT_BALANCE_W; ew = DEFAULT_BUDGET_W; sumW = 1.0;
        }
        // Normalize weights to sum to 1.0
        qw /= sumW; rw /= sumW; dw /= sumW; bw /= sumW; ew /= sumW;

        Map<Long, String> controllerByTeam = new HashMap<>();
        for (RoomParticipant p : participantRepo.findByRoomIdAndRemovedFalseOrderByJoinedAtAsc(room.getId())) {
            if (p.getTeam() != null) {
                controllerByTeam.putIfAbsent(p.getTeam().getId(), p.getDisplayName());
            }
        }

        List<RoomTeamState> teamStates = teamStateRepo.findByRoomIdOrderByTeamTeamNameAsc(room.getId());
        List<RoomDtos.TeamEvaluationDto> evals = new ArrayList<>();

        RoomDtos.EvaluatedPlayerDto globalBestRaider = null;
        RoomDtos.EvaluatedPlayerDto globalBestDefender = null;
        RoomDtos.EvaluatedPlayerDto globalBestValue = null;
        double globalBestValueRatio = -1.0;

        for (RoomTeamState rts : teamStates) {
            List<RoomSquadEntry> entries = squadEntryRepo
                .findByRoomIdAndTeamIdOrderByPurchasePriceDesc(room.getId(), rts.getTeam().getId());

            List<RoomDtos.EvaluatedPlayerDto> squadDtos = new ArrayList<>();
            double overallSum = 0, raidSum = 0, defSum = 0, consistencySum = 0;
            int raidCount = 0, defCount = 0, arCount = 0;
            int raiderAxisCount = 0, defAxisCount = 0;

            RoomDtos.EvaluatedPlayerDto strongest = null;
            RoomDtos.EvaluatedPlayerDto bestValue = null;
            double bestValueRatio = -1.0;
            RoomDtos.EvaluatedPlayerDto bestRaider = null;
            RoomDtos.EvaluatedPlayerDto bestDefender = null;

            for (RoomSquadEntry e : entries) {
                Player p = e.getPlayer();
                PlayerRating r = ratingRepo.findByPlayerId(p.getId()).orElse(null);
                double ovr = r != null ? r.getOverallRating().doubleValue() : 50.0;
                double rRat = r != null ? r.getRaidRating().doubleValue() : 40.0;
                double dRat = r != null ? r.getDefenseRating().doubleValue() : 40.0;
                double con = r != null ? r.getConsistencyRating().doubleValue() : 50.0;
                double price = Math.max(1.0, e.getPurchasePrice().doubleValue());
                double valRatio = ovr / price; // rating points per lakh

                RoomDtos.EvaluatedPlayerDto pd = new RoomDtos.EvaluatedPlayerDto(
                    p.getId(),
                    p.getPlayerName(),
                    p.getProfileImageUrl(),
                    p.getPosition(),
                    e.getPurchasePrice(),
                    bd(ovr),
                    bd(rRat),
                    bd(dRat),
                    bd(con),
                    bd(valRatio * 10.0)
                );
                squadDtos.add(pd);

                overallSum += ovr;
                consistencySum += con;

                if (p.getPosition() == Enums.Position.RAIDER) {
                    raidCount++;
                    raidSum += rRat;
                    raiderAxisCount++;
                    if (bestRaider == null || rRat > bestRaider.raidRating().doubleValue()) bestRaider = pd;
                    if (globalBestRaider == null || rRat > globalBestRaider.raidRating().doubleValue()) globalBestRaider = pd;
                } else if (p.getPosition() == Enums.Position.DEFENDER) {
                    defCount++;
                    defSum += dRat;
                    defAxisCount++;
                    if (bestDefender == null || dRat > bestDefender.defenseRating().doubleValue()) bestDefender = pd;
                    if (globalBestDefender == null || dRat > globalBestDefender.defenseRating().doubleValue()) globalBestDefender = pd;
                } else {
                    arCount++;
                    raidSum += rRat;
                    defSum += dRat;
                    raiderAxisCount++;
                    defAxisCount++;
                    if (bestRaider == null || rRat > bestRaider.raidRating().doubleValue()) bestRaider = pd;
                    if (bestDefender == null || dRat > bestDefender.defenseRating().doubleValue()) bestDefender = pd;
                    if (globalBestRaider == null || rRat > globalBestRaider.raidRating().doubleValue()) globalBestRaider = pd;
                    if (globalBestDefender == null || dRat > globalBestDefender.defenseRating().doubleValue()) globalBestDefender = pd;
                }

                if (strongest == null || ovr > strongest.overallRating().doubleValue()) strongest = pd;
                if (valRatio > bestValueRatio) {
                    bestValueRatio = valRatio;
                    bestValue = pd;
                }
                if (valRatio > globalBestValueRatio) {
                    globalBestValueRatio = valRatio;
                    globalBestValue = pd;
                }
            }

            int n = entries.size();
            double avgQuality = n == 0 ? 0.0 : overallSum / n;
            double raiderStrength = raiderAxisCount == 0 ? 0.0 : raidSum / raiderAxisCount;
            double defenderStrength = defAxisCount == 0 ? 0.0 : defSum / defAxisCount;
            double arStrength = arCount == 0 ? 0.0 :
                squadDtos.stream()
                    .filter(s -> s.position() == Enums.Position.ALL_ROUNDER)
                    .mapToDouble(s -> s.overallRating().doubleValue())
                    .average().orElse(0.0);
            double avgConsistency = n == 0 ? 0.0 : consistencySum / n;

            int foreignCount = rts.getForeignPlayersCount() != null ? rts.getForeignPlayersCount() : 0;
            int minSq = room.getMinSquadSize() != null ? room.getMinSquadSize() : 18;
            int maxSq = room.getMaxSquadSize() != null ? room.getMaxSquadSize() : 25;
            int minFor = room.getMinForeignPlayers() != null ? room.getMinForeignPlayers() : 2;
            int maxFor = room.getMaxForeignPlayers() != null ? room.getMaxForeignPlayers() : 4;

            // Balance score (0–100): rewards meeting PKL squad requirements (min 18 total, 2–4 foreign, raiding + defense coverage)
            double rCov = Math.min(1.0, raidCount / 4.0);
            double dCov = Math.min(1.0, defCount / 4.0);
            double forCov = foreignCount >= minFor && foreignCount <= maxFor ? 1.0 : Math.min(1.0, foreignCount / Math.max(1.0, minFor));
            double sizeCov = Math.min(1.0, n / (double) Math.max(1, minSq));
            double balanceScore = n == 0 ? 0.0 : (0.25 * rCov + 0.25 * dCov + 0.20 * forCov + 0.30 * sizeCov) * 100.0;

            boolean squadComplete = n >= minSq && n <= maxSq && foreignCount >= minFor && foreignCount <= maxFor;
            String completenessNote = n == 0
                ? "No players purchased"
                : squadComplete
                ? String.format("Valid PKL squad (%d/%d total, %d/%d foreign)", n, maxSq, foreignCount, maxFor)
                : String.format("Incomplete squad (%d/%d min players, %d/%d min foreign; %dR / %dD / %dAR)", n, minSq, foreignCount, minFor, raidCount, defCount, arCount);

            // Budget efficiency (0–100): value per lakh spent, penalized slightly if barely spent
            double spent = rts.getTotalSpending().doubleValue();
            double initial = Math.max(1.0, rts.getInitialPurse().doubleValue());
            double efficiencyScore;
            if (n == 0 || spent <= 0) {
                efficiencyScore = 0.0;
            } else {
                double ratingPer100L = (overallSum / spent) * 100.0;
                double rawEff = Math.min(100.0, ratingPer100L * 0.45);
                double utilizationBonus = Math.min(1.0, spent / (initial * 0.40)) * 20.0;
                efficiencyScore = Math.min(100.0, rawEff * 0.8 + utilizationBonus);
            }

            // Weighted final Team Strength Score (0–100)
            double weightedScore = n == 0 ? 0.0 : (
                qw * avgQuality +
                rw * raiderStrength +
                dw * defenderStrength +
                bw * balanceScore +
                ew * efficiencyScore
            );
            // Incomplete squads receive a modest proportional factor so tiny 1-player teams don't beat balanced full squads
            if (n > 0 && !squadComplete) {
                double factor = 0.72 + 0.28 * sizeCov;
                weightedScore *= factor;
            }
            weightedScore = Math.max(0.0, Math.min(100.0, weightedScore));

            String explanation = buildExplanation(
                rts.getTeam().getTeamName(), n, weightedScore, avgQuality,
                raiderStrength, defenderStrength, balanceScore, efficiencyScore,
                squadComplete, spent, rts.getRemainingPurse().doubleValue(), strongest
            );

            evals.add(new RoomDtos.TeamEvaluationDto(
                0, // rank assigned after sorting
                rts.getTeam().getId(),
                rts.getTeam().getTeamName(),
                rts.getTeam().getShortCode(),
                rts.getTeam().getPrimaryColor(),
                rts.getTeam().getAccentColor(),
                controllerByTeam.get(rts.getTeam().getId()),
                bd(weightedScore),
                bd(raiderStrength),
                bd(defenderStrength),
                bd(arStrength),
                bd(balanceScore),
                bd(efficiencyScore),
                bd(avgConsistency),
                bd(avgQuality),
                rts.getInitialPurse(),
                rts.getRemainingPurse(),
                rts.getTotalSpending(),
                n,
                raidCount,
                defCount,
                arCount,
                squadComplete,
                completenessNote,
                strongest,
                bestValue,
                bestRaider,
                bestDefender,
                squadDtos,
                explanation
            ));
        }

        // Sort strictly by AI overallTeamRating desc (NOT spending!), tie-break by balance then remaining purse
        evals.sort(Comparator
            .comparing(RoomDtos.TeamEvaluationDto::overallTeamRating)
            .thenComparing(RoomDtos.TeamEvaluationDto::squadBalanceScore)
            .thenComparing(RoomDtos.TeamEvaluationDto::remainingPurse)
            .reversed());

        List<RoomDtos.TeamEvaluationDto> ranked = new ArrayList<>();
        for (int i = 0; i < evals.size(); i++) {
            RoomDtos.TeamEvaluationDto e = evals.get(i);
            ranked.add(new RoomDtos.TeamEvaluationDto(
                i + 1, e.teamId(), e.teamName(), e.shortCode(), e.primaryColor(), e.accentColor(),
                e.controllerName(), e.overallTeamRating(), e.raiderRating(), e.defenderRating(),
                e.allRounderRating(), e.squadBalanceScore(), e.budgetEfficiencyScore(), e.consistencyScore(),
                e.averagePlayerRating(), e.initialPurse(), e.remainingPurse(), e.totalSpending(),
                e.playersPurchased(), e.raidersCount(), e.defendersCount(), e.allRoundersCount(),
                e.squadComplete(), e.completenessNote(), e.strongestPlayer(), e.bestValuePurchase(),
                e.strongestRaider(), e.strongestDefender(), e.squad(), e.explanation()
            ));
        }

        RoomDtos.TeamEvaluationDto winner = ranked.size() > 0 && ranked.get(0).playersPurchased() > 0 ? ranked.get(0) : null;
        RoomDtos.TeamEvaluationDto runnerUp = ranked.size() > 1 && ranked.get(1).playersPurchased() > 0 ? ranked.get(1) : null;
        RoomDtos.TeamEvaluationDto third = ranked.size() > 2 && ranked.get(2).playersPurchased() > 0 ? ranked.get(2) : null;

        String headline = winner == null
            ? "No players have been purchased yet — complete the auction to reveal the AI-ranked Best Team."
            : String.format(
                "%s wins #1 AI Team Rating (%.2f/100) — %s",
                winner.teamName(),
                winner.overallTeamRating().doubleValue(),
                winner.explanation()
            );

        Map<String, Double> usedWeights = new LinkedHashMap<>();
        usedWeights.put("overallQuality", round2(qw * 100));
        usedWeights.put("raiderStrength", round2(rw * 100));
        usedWeights.put("defenderStrength", round2(dw * 100));
        usedWeights.put("squadBalance", round2(bw * 100));
        usedWeights.put("budgetEfficiency", round2(ew * 100));

        return new RoomDtos.RoomEvaluationResponse(
            room.getRoomCode(),
            room.getRoomName(),
            room.getStatus(),
            room.getInitialPurse(),
            usedWeights,
            winner,
            runnerUp,
            third,
            ranked,
            globalBestRaider,
            globalBestDefender,
            globalBestValue,
            headline,
            "AI Team Ratings evaluate calculated squad quality, position balance, and budget efficiency. They are strictly separate from live auction winning bids — the team that spent the most money does not automatically win."
        );
    }

    private String buildExplanation(
        String name, int n, double score, double avgQ, double rStr, double dStr,
        double bal, double eff, boolean complete, double spent, double rem,
        RoomDtos.EvaluatedPlayerDto strongest
    ) {
        if (n == 0) return name + " has not purchased any players yet.";
        String base = String.format(
            "%s scored %.1f/100 across %d player%s (Avg Quality %.1f, Raid %.1f, Defense %.1f, Balance %.1f, Budget Efficiency %.1f; Spent ₹%.1fL, Left ₹%.1fL).",
            name, score, n, n == 1 ? "" : "s", avgQ, rStr, dStr, bal, eff, spent, rem
        );
        if (strongest != null) {
            base += " Anchored by " + strongest.playerName() + " (" + strongest.overallRating() + "/100).";
        }
        if (!complete) {
            base += " Penalty applied for incomplete squad depth.";
        }
        return base;
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

