package com.pklauction.service;

import com.pklauction.domain.*;
import com.pklauction.dto.PlayerDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.PlayerRatingRepository;
import com.pklauction.repository.PlayerRepository;
import com.pklauction.repository.PlayerStatisticsRepository;
import com.pklauction.repository.RatingConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
public class RatingService {

    public static final String DEFAULT_CONFIG = "DEFAULT";

    private final RatingConfigRepository configRepo;
    private final PlayerRepository playerRepo;
    private final PlayerStatisticsRepository statsRepo;
    private final PlayerRatingRepository ratingRepo;

    public RatingService(
        RatingConfigRepository configRepo,
        PlayerRepository playerRepo,
        PlayerStatisticsRepository statsRepo,
        PlayerRatingRepository ratingRepo
    ) {
        this.configRepo = configRepo;
        this.playerRepo = playerRepo;
        this.statsRepo = statsRepo;
        this.ratingRepo = ratingRepo;
    }

    @Transactional
    public RatingConfig getOrCreateDefaultConfig() {
        return configRepo.findByConfigName(DEFAULT_CONFIG)
            .orElseGet(() -> configRepo.save(new RatingConfig()));
    }

    public PlayerDtos.RatingConfigDto getConfigDto() {
        return toConfigDto(getOrCreateDefaultConfig());
    }

    @Transactional
    public PlayerDtos.RatingConfigDto updateConfig(PlayerDtos.RatingConfigDto dto) {
        validateSum100("Raider weights",
            dto.raiderRaidSrWeight(), dto.raiderAvgRaidWeight(),
            dto.raiderTotalRaidWeight(), dto.raiderConsistencyWeight(), dto.raiderMatchesWeight());
        validateSum100("Defender weights",
            dto.defenderTackleSrWeight(), dto.defenderAvgTackleWeight(),
            dto.defenderTotalTackleWeight(), dto.defenderConsistencyWeight(), dto.defenderMatchesWeight());
        validateSum100("All-Rounder weights",
            dto.allrounderRaidWeight(), dto.allrounderDefenseWeight(),
            dto.allrounderConsistencyWeight(), dto.allrounderMatchesWeight());

        RatingConfig cfg = getOrCreateDefaultConfig();
        cfg.setRaiderRaidSrWeight(dto.raiderRaidSrWeight());
        cfg.setRaiderAvgRaidWeight(dto.raiderAvgRaidWeight());
        cfg.setRaiderTotalRaidWeight(dto.raiderTotalRaidWeight());
        cfg.setRaiderConsistencyWeight(dto.raiderConsistencyWeight());
        cfg.setRaiderMatchesWeight(dto.raiderMatchesWeight());

        cfg.setDefenderTackleSrWeight(dto.defenderTackleSrWeight());
        cfg.setDefenderAvgTackleWeight(dto.defenderAvgTackleWeight());
        cfg.setDefenderTotalTackleWeight(dto.defenderTotalTackleWeight());
        cfg.setDefenderConsistencyWeight(dto.defenderConsistencyWeight());
        cfg.setDefenderMatchesWeight(dto.defenderMatchesWeight());

        cfg.setAllrounderRaidWeight(dto.allrounderRaidWeight());
        cfg.setAllrounderDefenseWeight(dto.allrounderDefenseWeight());
        cfg.setAllrounderConsistencyWeight(dto.allrounderConsistencyWeight());
        cfg.setAllrounderMatchesWeight(dto.allrounderMatchesWeight());
        cfg.setUpdatedAt(Instant.now());

        cfg = configRepo.save(cfg);
        recalculateAll();
        return toConfigDto(cfg);
    }

    private void validateSum100(String label, BigDecimal... weights) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal w : weights) {
            if (w == null || w.compareTo(BigDecimal.ZERO) < 0) {
                throw ApiException.badRequest(label + " must be non-negative numbers.");
            }
            sum = sum.add(w);
        }
        if (sum.subtract(BigDecimal.valueOf(100)).abs().compareTo(BigDecimal.valueOf(0.5)) > 0) {
            throw ApiException.badRequest(label + " must sum to 100% (got " + sum + "%).");
        }
    }

    @Transactional
    public PlayerRating calculateAndSave(Player player, PlayerStatistics stats) {
        RatingConfig cfg = getOrCreateDefaultConfig();
        if (stats == null) {
            stats = statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(player.getId()).orElse(null);
        }

        double matches = stats != null ? stats.getMatchesPlayed() : 0;
        double raidSr = stats != null ? stats.getRaidSuccessRate().doubleValue() : 0;
        double tackleSr = stats != null ? stats.getTackleSuccessRate().doubleValue() : 0;
        double avgRaid = stats != null ? stats.getAverageRaidPoints().doubleValue() : 0;
        double avgTackle = stats != null ? stats.getAverageTacklePoints().doubleValue() : 0;
        double totRaid = stats != null ? stats.getTotalRaidPoints() : 0;
        double totTackle = stats != null ? stats.getTotalTacklePoints() : 0;
        double consistency = stats != null ? stats.getConsistencyInput().doubleValue() : 65.0;

        double normRaidSr = clamp(raidSr / 75.0 * 100.0);
        double normAvgRaid = clamp(avgRaid / 11.0 * 100.0);
        double normTotRaid = clamp(totRaid / 1500.0 * 100.0);

        double normTackleSr = clamp(tackleSr / 68.0 * 100.0);
        double normAvgTackle = clamp(avgTackle / 3.8 * 100.0);
        double normTotTackle = clamp(totTackle / 500.0 * 100.0);

        double normMatches = clamp(matches / 150.0 * 100.0);
        double normConsistency = clamp(consistency);

        double raidRating =
            (cfg.getRaiderRaidSrWeight().doubleValue() / 100.0) * normRaidSr +
            (cfg.getRaiderAvgRaidWeight().doubleValue() / 100.0) * normAvgRaid +
            (cfg.getRaiderTotalRaidWeight().doubleValue() / 100.0) * normTotRaid +
            (cfg.getRaiderConsistencyWeight().doubleValue() / 100.0) * normConsistency +
            (cfg.getRaiderMatchesWeight().doubleValue() / 100.0) * normMatches;

        double defenseRating =
            (cfg.getDefenderTackleSrWeight().doubleValue() / 100.0) * normTackleSr +
            (cfg.getDefenderAvgTackleWeight().doubleValue() / 100.0) * normAvgTackle +
            (cfg.getDefenderTotalTackleWeight().doubleValue() / 100.0) * normTotTackle +
            (cfg.getDefenderConsistencyWeight().doubleValue() / 100.0) * normConsistency +
            (cfg.getDefenderMatchesWeight().doubleValue() / 100.0) * normMatches;

        double overall;
        String breakdown;
        if (player.getPosition() == Enums.Position.RAIDER) {
            overall = raidRating;
            breakdown = String.format(
                "Raider Formula: %.0f%%×RaidSR(%.1f) + %.0f%%×AvgRaid(%.1f) + %.0f%%×TotRaid(%.1f) + %.0f%%×Consistency(%.1f) + %.0f%%×Matches(%.1f) = %.2f",
                cfg.getRaiderRaidSrWeight().doubleValue(), normRaidSr,
                cfg.getRaiderAvgRaidWeight().doubleValue(), normAvgRaid,
                cfg.getRaiderTotalRaidWeight().doubleValue(), normTotRaid,
                cfg.getRaiderConsistencyWeight().doubleValue(), normConsistency,
                cfg.getRaiderMatchesWeight().doubleValue(), normMatches,
                overall
            );
        } else if (player.getPosition() == Enums.Position.DEFENDER) {
            overall = defenseRating;
            breakdown = String.format(
                "Defender Formula: %.0f%%×TackleSR(%.1f) + %.0f%%×AvgTackle(%.1f) + %.0f%%×TotTackle(%.1f) + %.0f%%×Consistency(%.1f) + %.0f%%×Matches(%.1f) = %.2f",
                cfg.getDefenderTackleSrWeight().doubleValue(), normTackleSr,
                cfg.getDefenderAvgTackleWeight().doubleValue(), normAvgTackle,
                cfg.getDefenderTotalTackleWeight().doubleValue(), normTotTackle,
                cfg.getDefenderConsistencyWeight().doubleValue(), normConsistency,
                cfg.getDefenderMatchesWeight().doubleValue(), normMatches,
                overall
            );
        } else {
            double blended =
                (cfg.getAllrounderRaidWeight().doubleValue() / 100.0) * raidRating +
                (cfg.getAllrounderDefenseWeight().doubleValue() / 100.0) * defenseRating +
                (cfg.getAllrounderConsistencyWeight().doubleValue() / 100.0) * normConsistency +
                (cfg.getAllrounderMatchesWeight().doubleValue() / 100.0) * normMatches;
            double dominantBoost = Math.max(raidRating, defenseRating) * 0.18;
            overall = clamp(0.85 * blended + dominantBoost);
            breakdown = String.format(
                "All-Rounder Formula: 0.85×(%.0f%%×Raid(%.1f) + %.0f%%×Defense(%.1f) + %.0f%%×Consistency(%.1f) + %.0f%%×Matches(%.1f)) + EliteAxisBoost(%.1f) = %.2f",
                cfg.getAllrounderRaidWeight().doubleValue(), raidRating,
                cfg.getAllrounderDefenseWeight().doubleValue(), defenseRating,
                cfg.getAllrounderConsistencyWeight().doubleValue(), normConsistency,
                cfg.getAllrounderMatchesWeight().doubleValue(), normMatches,
                dominantBoost, overall
            );
        }

        PlayerRating rating = ratingRepo.findByPlayerId(player.getId()).orElseGet(PlayerRating::new);
        rating.setPlayer(player);
        rating.setOverallRating(bd(overall));
        rating.setRaidRating(bd(raidRating));
        rating.setDefenseRating(bd(defenseRating));
        rating.setConsistencyRating(bd(normConsistency));
        rating.setMatchParticipationScore(bd(normMatches));
        rating.setRatingCategory(categorize(overall));
        rating.setFitnessIndicator(matches >= 80 ? "High durability (data-based)" : "Data-dependent");
        rating.setCalculationBreakdown(breakdown);
        rating.setDataSource(Enums.DataSource.STATISTICALLY_CALCULATED);
        rating.setCalculatedAt(Instant.now());

        return ratingRepo.save(rating);
    }

    @Transactional
    public int recalculateAll() {
        List<Player> players = playerRepo.findAll();
        for (Player p : players) {
            calculateAndSave(p, null);
        }
        return players.size();
    }

    public PlayerDtos.PlayerRatingDto getPlayerRating(Long playerId) {
        Player player = playerRepo.findById(playerId)
            .orElseThrow(() -> ApiException.notFound("Player not found: " + playerId));
        PlayerRating rating = ratingRepo.findByPlayerId(playerId)
            .orElseGet(() -> calculateAndSave(player, null));
        return toDto(rating);
    }

    public static String categorize(double score) {
        if (score >= 90.0) return "Elite";
        if (score >= 80.0) return "Excellent";
        if (score >= 70.0) return "Good";
        if (score >= 60.0) return "Average";
        return "Developing";
    }

    public static PlayerDtos.PlayerRatingDto toDto(PlayerRating r) {
        if (r == null) return null;
        return new PlayerDtos.PlayerRatingDto(
            r.getPlayer().getId(),
            r.getOverallRating(),
            r.getRaidRating(),
            r.getDefenseRating(),
            r.getConsistencyRating(),
            r.getMatchParticipationScore(),
            r.getRatingCategory(),
            r.getFitnessIndicator(),
            r.getCalculationBreakdown(),
            r.getDataSource(),
            r.getCalculatedAt()
        );
    }

    private PlayerDtos.RatingConfigDto toConfigDto(RatingConfig c) {
        return new PlayerDtos.RatingConfigDto(
            c.getRaiderRaidSrWeight(),
            c.getRaiderAvgRaidWeight(),
            c.getRaiderTotalRaidWeight(),
            c.getRaiderConsistencyWeight(),
            c.getRaiderMatchesWeight(),
            c.getDefenderTackleSrWeight(),
            c.getDefenderAvgTackleWeight(),
            c.getDefenderTotalTackleWeight(),
            c.getDefenderConsistencyWeight(),
            c.getDefenderMatchesWeight(),
            c.getAllrounderRaidWeight(),
            c.getAllrounderDefenseWeight(),
            c.getAllrounderConsistencyWeight(),
            c.getAllrounderMatchesWeight(),
            c.getUpdatedAt()
        );
    }

    private static double clamp(double val) {
        return Math.max(0.0, Math.min(100.0, val));
    }

    private static BigDecimal bd(double val) {
        return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP);
    }
}

