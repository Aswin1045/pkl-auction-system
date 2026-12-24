package com.pklauction.service;

import com.pklauction.domain.*;
import com.pklauction.dto.AiDtos;
import com.pklauction.dto.TeamDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class AiEvaluationService {

    private static final String AI_DISCLAIMER =
        "AI Team Suitability is an analytical recommendation only and NEVER overrides the highest valid bid in Real Auction mode.";

    private final PlayerRepository playerRepo;
    private final PlayerStatisticsRepository statsRepo;
    private final PlayerRatingRepository ratingRepo;
    private final PlayerPredictionRepository predictionRepo;
    private final TeamRepository teamRepo;
    private final TeamSquadRepository squadRepo;
    private final TeamRecommendationRepository recRepo;
    private final TeamService teamService;
    private final MlClientService mlClientService;
    private final AuctionRepository auctionRepo;
    private final AuctionPlayerRepository auctionPlayerRepo;
    private final AuctionResultRepository resultRepo;
    private final NotificationService notificationService;

    public AiEvaluationService(
        PlayerRepository playerRepo,
        PlayerStatisticsRepository statsRepo,
        PlayerRatingRepository ratingRepo,
        PlayerPredictionRepository predictionRepo,
        TeamRepository teamRepo,
        TeamSquadRepository squadRepo,
        TeamRecommendationRepository recRepo,
        TeamService teamService,
        MlClientService mlClientService,
        AuctionRepository auctionRepo,
        AuctionPlayerRepository auctionPlayerRepo,
        AuctionResultRepository resultRepo,
        NotificationService notificationService
    ) {
        this.playerRepo = playerRepo;
        this.statsRepo = statsRepo;
        this.ratingRepo = ratingRepo;
        this.predictionRepo = predictionRepo;
        this.teamRepo = teamRepo;
        this.squadRepo = squadRepo;
        this.recRepo = recRepo;
        this.teamService = teamService;
        this.mlClientService = mlClientService;
        this.auctionRepo = auctionRepo;
        this.auctionPlayerRepo = auctionPlayerRepo;
        this.resultRepo = resultRepo;
        this.notificationService = notificationService;
    }

    @Transactional
    public AiDtos.TeamSuitabilityResponse evaluateTeamSuitability(Long playerId) {
        Player player = playerRepo.findById(playerId)
            .orElseThrow(() -> ApiException.notFound("Player not found: " + playerId));
        PlayerRating rating = ratingRepo.findByPlayerId(playerId).orElse(null);
        PlayerPrediction pred = predictionRepo.findByPlayerId(playerId).orElse(null);
        double estPrice = pred != null ? pred.getPredictedPrice().doubleValue() : player.getBasePrice().doubleValue();
        double playerRatingVal = rating != null ? rating.getOverallRating().doubleValue() : 70.0;

        List<Team> teams = teamRepo.findAll();
        recRepo.deleteByPlayerId(playerId);

        List<AiDtos.TeamSuitabilityItem> ranked = new ArrayList<>();
        for (Team team : teams) {
            TeamDtos.TeamSummaryDto ts = teamService.toSummaryDto(team);
            boolean eligible = ts.squadSize() < ts.maxSquadSize()
                && team.getRemainingPurse().doubleValue() >= player.getBasePrice().doubleValue();

            int currentInPos = switch (player.getPosition()) {
                case RAIDER -> ts.raidersCount();
                case DEFENDER -> ts.defendersCount();
                case ALL_ROUNDER -> ts.allRoundersCount();
            };
            int targetInPos = switch (player.getPosition()) {
                case RAIDER -> ts.targetRaiders();
                case DEFENDER -> ts.targetDefenders();
                case ALL_ROUNDER -> ts.targetAllRounders();
            };

            double posGap = Math.max(0.0, (double) (targetInPos - currentInPos) / Math.max(1, targetInPos));
            double posNeedScore = Math.min(100.0, 20.0 + posGap * 80.0);
            String posNeedLabel = posGap >= 0.65 ? "High" : (posGap >= 0.30 ? "Medium" : "Low");

            double remaining = team.getRemainingPurse().doubleValue();
            int slotsLeft = Math.max(1, ts.maxSquadSize() - ts.squadSize());
            double avgPerSlot = remaining / slotsLeft;
            double budgetScore;
            String budgetLabel;
            if (remaining < player.getBasePrice().doubleValue() || ts.squadSize() >= ts.maxSquadSize()) {
                budgetScore = 5.0;
                budgetLabel = "Ineligible";
            } else if (remaining >= estPrice && estPrice <= avgPerSlot * 2.1 && estPrice <= remaining * 0.45) {
                budgetScore = 95.0;
                budgetLabel = "Excellent";
            } else if (remaining >= estPrice && estPrice <= remaining * 0.68) {
                budgetScore = 80.0;
                budgetLabel = "Good";
            } else if (remaining >= player.getBasePrice().doubleValue()) {
                budgetScore = 52.0;
                budgetLabel = "Tight";
            } else {
                budgetScore = 20.0;
                budgetLabel = "Risky";
            }

            // Squad balance bonus: reward teams whose current average rating is below player's rating
            double squadAvg = ts.averageSquadRating().doubleValue();
            double uplift = ts.squadSize() == 0 ? 15.0 : Math.max(-5.0, playerRatingVal - squadAvg);
            double balanceScore = Math.min(100.0, Math.max(25.0, 62.0 + uplift * 1.4));
            String balanceLabel = balanceScore >= 82 ? "Excellent" : (balanceScore >= 65 ? "Good" : "Moderate");

            double total = 0.35 * posNeedScore + 0.35 * budgetScore + 0.15 * balanceScore + 0.15 * playerRatingVal;
            if (!eligible) total *= 0.25;
            total = Math.min(100.0, Math.max(0.0, total));

            String explanation = String.format(
                "%s has %d/%d %ss (%s need), ₹%.1fL purse remaining vs ₹%.1fL est. price (%s budget fit), and %s squad balance impact.",
                team.getTeamName(),
                currentInPos,
                targetInPos,
                player.getPosition().name().toLowerCase().replace('_', ' '),
                posNeedLabel.toLowerCase(),
                remaining,
                estPrice,
                budgetLabel.toLowerCase(),
                balanceLabel.toLowerCase()
            );

            TeamRecommendation rec = new TeamRecommendation();
            rec.setPlayer(player);
            rec.setTeam(team);
            rec.setSuitabilityScore(bd(total));
            rec.setBudgetFit(budgetLabel);
            rec.setPositionNeed(posNeedLabel);
            rec.setSquadBalanceFit(balanceLabel);
            rec.setExplanation(explanation);
            rec.setProvenanceLabel("AI_RECOMMENDATION");
            rec.setComputedAt(Instant.now());
            recRepo.save(rec);

            ranked.add(new AiDtos.TeamSuitabilityItem(
                team.getId(),
                team.getTeamName(),
                team.getShortCode(),
                team.getPrimaryColor(),
                team.getAccentColor(),
                team.getRemainingPurse(),
                bd(total),
                budgetLabel,
                posNeedLabel,
                balanceLabel,
                eligible,
                explanation,
                "AI_RECOMMENDATION"
            ));
        }

        ranked.sort(Comparator.comparing(AiDtos.TeamSuitabilityItem::suitabilityScore).reversed());
        AiDtos.TeamSuitabilityItem top = ranked.stream().filter(AiDtos.TeamSuitabilityItem::eligible).findFirst().orElse(null);

        return new AiDtos.TeamSuitabilityResponse(
            player.getId(),
            player.getPlayerName(),
            player.getPosition(),
            bd(estPrice),
            top,
            ranked,
            "AI_RECOMMENDATION",
            AI_DISCLAIMER
        );
    }

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public AiDtos.TeamRecommendationsResponse recommendPlayersForTeam(Long teamId, int topK) {
        Team team = teamRepo.findById(teamId)
            .orElseThrow(() -> ApiException.notFound("Team not found: " + teamId));
        TeamDtos.TeamSummaryDto ts = teamService.toSummaryDto(team);

        List<Player> available = playerRepo.findAll().stream()
            .filter(p -> !squadRepo.existsByPlayerId(p.getId()))
            .toList();

        // Try Python ML microservice first
        Map<String, Object> teamCtx = new LinkedHashMap<>();
        teamCtx.put("team_id", team.getId());
        teamCtx.put("team_name", team.getTeamName());
        teamCtx.put("remaining_purse_lakhs", team.getRemainingPurse().doubleValue());
        teamCtx.put("initial_purse_lakhs", team.getInitialPurse().doubleValue());
        teamCtx.put("squad_size", ts.squadSize());
        teamCtx.put("max_squad_size", ts.maxSquadSize());
        teamCtx.put("raider_count", ts.raidersCount());
        teamCtx.put("defender_count", ts.defendersCount());
        teamCtx.put("all_rounder_count", ts.allRoundersCount());
        teamCtx.put("target_raiders", ts.targetRaiders());
        teamCtx.put("target_defenders", ts.targetDefenders());
        teamCtx.put("target_all_rounders", ts.targetAllRounders());
        teamCtx.put("average_squad_rating", ts.averageSquadRating().doubleValue());

        List<Map<String, Object>> candidates = new ArrayList<>();
        Map<Long, Player> byId = new HashMap<>();
        for (Player p : available) {
            byId.put(p.getId(), p);
            PlayerStatistics s = statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(p.getId()).orElse(null);
            PlayerRating r = ratingRepo.findByPlayerId(p.getId()).orElse(null);
            PlayerPrediction pred = predictionRepo.findByPlayerId(p.getId()).orElse(null);
            Map<String, Object> payload = mlClientService.buildPlayerPayload(p, s, r);
            if (pred != null) payload.put("predicted_price_lakhs", pred.getPredictedPrice().doubleValue());
            candidates.add(payload);
        }

        List<AiDtos.PlayerRecommendationItem> items = new ArrayList<>();
        if (!candidates.isEmpty()) {
            Map<String, Object> mlResp = mlClientService.callRecommendPlayers(Map.of(
                "team", teamCtx,
                "candidates", candidates,
                "top_k", topK
            ));
            if (mlResp != null && mlResp.get("recommendations") instanceof List<?> recList) {
                for (Object o : recList) {
                    if (o instanceof Map<?, ?> m) {
                        Long pid = Long.valueOf(String.valueOf(m.get("player_id")));
                        Player p = byId.get(pid);
                        if (p == null) continue;
                        items.add(new AiDtos.PlayerRecommendationItem(
                            pid,
                            p.getPlayerName(),
                            p.getProfileImageUrl(),
                            p.getPosition(),
                            new BigDecimal(String.valueOf(m.get("overall_rating"))).setScale(1, RoundingMode.HALF_UP),
                            new BigDecimal(String.valueOf(m.get("estimated_price_lakhs"))).setScale(2, RoundingMode.HALF_UP),
                            new BigDecimal(String.valueOf(m.get("recommendation_score"))).setScale(1, RoundingMode.HALF_UP),
                            String.valueOf(m.get("budget_fit")),
                            String.valueOf(m.get("position_need")),
                            String.valueOf(m.get("explanation")),
                            "AI_RECOMMENDATION"
                        ));
                    }
                }
            }
        }

        // Local fallback if ML service offline
        if (items.isEmpty() && !available.isEmpty()) {
            for (Player p : available) {
                PlayerRating r = ratingRepo.findByPlayerId(p.getId()).orElse(null);
                PlayerPrediction pred = predictionRepo.findByPlayerId(p.getId()).orElse(null);
                double ratingVal = r != null ? r.getOverallRating().doubleValue() : 70.0;
                double est = pred != null ? pred.getPredictedPrice().doubleValue() : p.getBasePrice().doubleValue();
                double remaining = team.getRemainingPurse().doubleValue();
                boolean affordable = remaining >= est;
                int cur = switch (p.getPosition()) {
                    case RAIDER -> ts.raidersCount();
                    case DEFENDER -> ts.defendersCount();
                    case ALL_ROUNDER -> ts.allRoundersCount();
                };
                int tgt = switch (p.getPosition()) {
                    case RAIDER -> ts.targetRaiders();
                    case DEFENDER -> ts.targetDefenders();
                    case ALL_ROUNDER -> ts.targetAllRounders();
                };
                double gap = Math.max(0.0, (double) (tgt - cur) / Math.max(1, tgt));
                double score = Math.min(100.0, 0.40 * ratingVal + 0.35 * (20 + gap * 80) + 0.25 * (affordable ? 88 : 15));
                items.add(new AiDtos.PlayerRecommendationItem(
                    p.getId(), p.getPlayerName(), p.getProfileImageUrl(), p.getPosition(),
                    bd(ratingVal), bd(est), bd(score),
                    affordable ? "Good" : "Over Budget",
                    gap >= 0.6 ? "High" : (gap >= 0.25 ? "Medium" : "Low"),
                    String.format("%s fills a %s need for %s (rating %.1f, est. ₹%.1fL).",
                        p.getPlayerName(), p.getPosition().name().toLowerCase().replace('_', ' '), team.getTeamName(), ratingVal, est),
                    "AI_RECOMMENDATION"
                ));
            }
            items.sort(Comparator.comparing(AiDtos.PlayerRecommendationItem::recommendationScore).reversed());
            items = items.stream().limit(topK).toList();
        }

        return new AiDtos.TeamRecommendationsResponse(
            team.getId(), team.getTeamName(), team.getRemainingPurse(), items, AI_DISCLAIMER
        );
    }

    @Transactional
    public Map<String, Object> executeAiDraftAssignment(AiDtos.DraftAssignmentRequest req) {
        Auction auction = auctionRepo.findById(req.auctionId())
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + req.auctionId()));
        if (!auction.isAiDraftModeEnabled()) {
            throw ApiException.badRequest(
                "AI Draft Mode is disabled for this auction. Enable AI Draft Mode in Auction Configuration to auto-assign players."
            );
        }
        Player player = playerRepo.findById(req.playerId())
            .orElseThrow(() -> ApiException.notFound("Player not found: " + req.playerId()));
        if (squadRepo.existsByPlayerId(player.getId())) {
            throw ApiException.conflict(player.getPlayerName() + " is already assigned to a team.");
        }

        AiDtos.TeamSuitabilityResponse eval = evaluateTeamSuitability(player.getId());
        if (eval.recommendedTeam() == null) {
            throw ApiException.conflict("No eligible team with sufficient purse and squad space found for " + player.getPlayerName());
        }

        Team winner = teamRepo.findByIdForUpdate(eval.recommendedTeam().teamId())
            .orElseThrow(() -> ApiException.notFound("Winning team not found"));
        BigDecimal assignedPrice = eval.estimatedPrice().min(winner.getRemainingPurse()).max(player.getBasePrice());
        if (assignedPrice.compareTo(winner.getRemainingPurse()) > 0) {
            assignedPrice = player.getBasePrice();
        }

        winner.setRemainingPurse(winner.getRemainingPurse().subtract(assignedPrice));
        winner.setTotalSpending(winner.getTotalSpending().add(assignedPrice));
        teamRepo.save(winner);

        player.setStatus(Enums.PlayerStatus.SOLD);
        playerRepo.save(player);

        TeamSquad ts = new TeamSquad();
        ts.setTeam(winner);
        ts.setPlayer(player);
        ts.setAuction(auction);
        ts.setPurchasePrice(assignedPrice);
        ts.setAcquisitionMode(Enums.DecisionMode.AI_DRAFT);
        squadRepo.save(ts);

        AuctionPlayer lot = auctionPlayerRepo.findByAuctionIdAndPlayerId(auction.getId(), player.getId()).orElse(null);
        if (lot != null) {
            lot.setStatus(Enums.LotStatus.SOLD);
            lot.setCurrentBid(assignedPrice);
            lot.setHighestTeam(winner);
            auctionPlayerRepo.save(lot);

            AuctionResult res = new AuctionResult();
            res.setAuction(auction);
            res.setAuctionPlayer(lot);
            res.setPlayer(player);
            res.setWinningTeam(winner);
            res.setFinalPrice(assignedPrice);
            res.setOutcome(Enums.AuctionOutcome.SOLD);
            res.setDecisionMode(Enums.DecisionMode.AI_DRAFT);
            res.setNotes("AI Draft assignment based on Team Suitability Score " + eval.recommendedTeam().suitabilityScore() + "/100");
            resultRepo.save(res);
        }

        notificationService.publish(
            "AI_DRAFT",
            "AI Draft Assignment: " + player.getPlayerName(),
            player.getPlayerName() + " assigned to " + winner.getTeamName() + " at ₹" + assignedPrice + "L (AI_DRAFT mode)."
        );

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("decisionMode", "AI_DRAFT");
        out.put("playerId", player.getId());
        out.put("playerName", player.getPlayerName());
        out.put("assignedTeamId", winner.getId());
        out.put("assignedTeamName", winner.getTeamName());
        out.put("assignedPrice", assignedPrice);
        out.put("suitabilityScore", eval.recommendedTeam().suitabilityScore());
        out.put("explanation", eval.recommendedTeam().explanation());
        return out;
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}

