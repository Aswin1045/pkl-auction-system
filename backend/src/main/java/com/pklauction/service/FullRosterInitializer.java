package com.pklauction.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pklauction.domain.*;
import com.pklauction.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;

/**
 * Safely upserts ALL 12 PKL Season 11 (2024) complete team rosters (~230 players)
 * WITHOUT deleting existing records or fabricating missing player statistics/photos.
 */
@Component
@Order(20)
public class FullRosterInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(FullRosterInitializer.class);

    private final boolean seedEnabled;
    private final ObjectMapper objectMapper;
    private final PlayerRepository playerRepo;
    private final PlayerStatisticsRepository statsRepo;
    private final PlayerSeasonRepository seasonRepo;
    private final RatingService ratingService;
    private final MlClientService mlClientService;

    public FullRosterInitializer(
        @Value("${app.seed.enabled:true}") boolean seedEnabled,
        ObjectMapper objectMapper,
        PlayerRepository playerRepo,
        PlayerStatisticsRepository statsRepo,
        PlayerSeasonRepository seasonRepo,
        RatingService ratingService,
        MlClientService mlClientService
    ) {
        this.seedEnabled = seedEnabled;
        this.objectMapper = objectMapper;
        this.playerRepo = playerRepo;
        this.statsRepo = statsRepo;
        this.seasonRepo = seasonRepo;
        this.ratingService = ratingService;
        this.mlClientService = mlClientService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) return;

        // 1. Backfill metadata on existing 24 seeded core players
        for (Player p : playerRepo.findAll()) {
            boolean changed = false;
            if (p.getNormalizedName() == null || p.getNormalizedName().isBlank()) {
                p.setNormalizedName(normalizeName(p.getPlayerName()));
                changed = true;
            }
            if (p.getActiveSeason() == null || p.getActiveSeason().isBlank()) {
                p.setActiveSeason("Season 11");
                changed = true;
            }
            if (p.getRosterStatus() == null || p.getRosterStatus().isBlank()) {
                p.setRosterStatus("ACTIVE_SQUAD");
                changed = true;
            }
            if (!p.isStatsVerified() && statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(p.getId())
                .map(s -> s.getMatchesPlayed() != null && s.getMatchesPlayed() > 0).orElse(false)) {
                p.setStatsVerified(true);
                changed = true;
            }
            if (changed) playerRepo.save(p);
        }

        // 2. Upsert complete Season 11 squads across all 12 franchises
        int imported = 0;
        int seasonRecordsAdded = 0;
        try (InputStream in = new ClassPathResource("data/pkl_season11_rosters.json").getInputStream()) {
            List<Map<String, Object>> teams = objectMapper.readValue(in, new TypeReference<>() {});
            for (Map<String, Object> teamBlock : teams) {
                String teamName = String.valueOf(teamBlock.get("team"));
                String sourceUrl = String.valueOf(teamBlock.get("sourceUrl"));
                String season = String.valueOf(teamBlock.getOrDefault("season", "Season 11"));
                String category = String.valueOf(teamBlock.getOrDefault("rosterCategory", "ACTIVE_SQUAD"));
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> players = (List<Map<String, Object>>) teamBlock.get("players");
                if (players == null) continue;

                for (Map<String, Object> pData : players) {
                    String rawName = String.valueOf(pData.get("name")).trim();
                    String norm = normalizeName(rawName);
                    Enums.Position pos = Enums.Position.valueOf(String.valueOf(pData.get("pos")).toUpperCase());
                    String nat = String.valueOf(pData.getOrDefault("nat", "India"));
                    String cat = String.valueOf(pData.getOrDefault("cat", "C"));
                    BigDecimal base = new BigDecimal(String.valueOf(pData.getOrDefault("base", 13)));
                    BigDecimal sold = pData.get("sold") != null ? new BigDecimal(String.valueOf(pData.get("sold"))) : null;

                    // Deduplicate by exact normalizedName+team first, OR unambiguous multi-word name
                    Player player = findExistingPlayer(norm, teamName, rawName);
                    if (player == null) {
                        player = new Player();
                        player.setPlayerKey(slug(rawName + "-" + teamName));
                        player.setPlayerName(rawName);
                        player.setNormalizedName(norm);
                        player.setNationality(nat);
                        player.setPosition(pos);
                        player.setCategory(cat);
                        player.setPreviousTeam(teamName);
                        player.setBasePrice(base);
                        if (sold != null) {
                            player.setHistoricalAuctionPrice(sold);
                            player.setHasVerifiedAuctionPrice(true);
                        }
                        player.setProfileSourceUrl(sourceUrl);
                        player.setActiveSeason(season);
                        player.setRosterStatus(category);
                        player.setStatsVerified(false);
                        player.setDataSource(Enums.DataSource.OFFICIALLY_SOURCED);
                        player.setStatus(Enums.PlayerStatus.AVAILABLE);
                        player.setNotes("Official PKL Season 11 (2024) squad roster entry. Detailed career statistics not yet imported.");
                        player.setImageSourceNote("No verified individual free-license portrait URL assigned");
                        player = playerRepo.save(player);

                        PlayerStatistics emptyStats = new PlayerStatistics();
                        emptyStats.setPlayer(player);
                        emptyStats.setSeason(season);
                        emptyStats.setDataSource(Enums.DataSource.OFFICIALLY_SOURCED);
                        emptyStats.setConsistencyInput(BigDecimal.valueOf(60.0));
                        statsRepo.save(emptyStats);

                        ratingService.calculateAndSave(player, emptyStats);
                        imported++;
                    } else {
                        boolean updated = false;
                        if (player.getProfileSourceUrl() == null || player.getProfileSourceUrl().isBlank()) {
                            player.setProfileSourceUrl(sourceUrl);
                            updated = true;
                        }
                        if (player.getActiveSeason() == null) {
                            player.setActiveSeason(season);
                            updated = true;
                        }
                        if (sold != null && !player.isHasVerifiedAuctionPrice()) {
                            player.setHistoricalAuctionPrice(sold);
                            player.setHasVerifiedAuctionPrice(true);
                            updated = true;
                        }
                        if (updated) playerRepo.save(player);
                    }

                    // Ensure Season 11 PlayerSeason record exists
                    if (seasonRepo.findByPlayerIdAndSeasonIgnoreCaseAndTeamNameIgnoreCase(player.getId(), season, teamName).isEmpty()) {
                        PlayerSeason ps = new PlayerSeason();
                        ps.setPlayer(player);
                        ps.setSeason(season);
                        ps.setTeamName(teamName);
                        ps.setRosterCategory(category);
                        ps.setPosition(pos);
                        ps.setBasePrice(base);
                        ps.setSoldPrice(sold);
                        ps.setSourceUrl(sourceUrl);
                        ps.setDataSource(Enums.DataSource.OFFICIALLY_SOURCED);
                        seasonRepo.save(ps);
                        seasonRecordsAdded++;
                    }
                }
            }
        } catch (Exception ex) {
            log.error("Failed to seed full Season 11 rosters: {}", ex.getMessage(), ex);
        }

        // 3. Add a few verified historical previous-team season records (multi-season tracking demonstration)
        seedVerifiedHistoricalSeason("pawan sehrawat", "Season 9", "Tamil Thalaivas", Enums.Position.ALL_ROUNDER, 226.0);
        seedVerifiedHistoricalSeason("pardeep narwal", "Season 10", "UP Yoddhas", Enums.Position.RAIDER, 90.0);
        seedVerifiedHistoricalSeason("mohammadreza shadloui chiyaneh", "Season 10", "Puneri Paltan", Enums.Position.ALL_ROUNDER, 235.0);
        seedVerifiedHistoricalSeason("fazel atrachali", "Season 10", "Gujarat Giants", Enums.Position.DEFENDER, 160.0);
        seedVerifiedHistoricalSeason("sachin tanwar", "Season 10", "Patna Pirates", Enums.Position.RAIDER, null);
        seedVerifiedHistoricalSeason("sunil kumar", "Season 10", "Jaipur Pink Panthers", Enums.Position.DEFENDER, null);
        seedVerifiedHistoricalSeason("manjeet dahiya", "Season 10", "Patna Pirates", Enums.Position.RAIDER, null);
        seedVerifiedHistoricalSeason("guman singh", "Season 10", "U Mumba", Enums.Position.RAIDER, null);
        seedVerifiedHistoricalSeason("bharat hooda", "Season 10", "Bengaluru Bulls", Enums.Position.ALL_ROUNDER, null);
        seedVerifiedHistoricalSeason("krishan dhull", "Season 10", "Patna Pirates", Enums.Position.DEFENDER, null);

        if (imported > 0 || seasonRecordsAdded > 0) {
            log.info("FullRosterInitializer complete: imported {} new players, added {} season records. Total unique players: {}",
                imported, seasonRecordsAdded, playerRepo.count());
        }
    }

    private void seedVerifiedHistoricalSeason(String normName, String season, String teamName, Enums.Position pos, Double sold) {
        playerRepo.findByNormalizedName(normName).stream().findFirst().ifPresent(player -> {
            if (seasonRepo.findByPlayerIdAndSeasonIgnoreCaseAndTeamNameIgnoreCase(player.getId(), season, teamName).isEmpty()) {
                PlayerSeason ps = new PlayerSeason();
                ps.setPlayer(player);
                ps.setSeason(season);
                ps.setTeamName(teamName);
                ps.setRosterCategory("HISTORICAL");
                ps.setPosition(pos);
                ps.setSoldPrice(sold != null ? BigDecimal.valueOf(sold) : null);
                ps.setDataSource(Enums.DataSource.OFFICIALLY_SOURCED);
                ps.setSourceUrl("https://www.prokabaddi.com");
                seasonRepo.save(ps);
            }
        });
    }

    private Player findExistingPlayer(String norm, String teamName, String rawName) {
        // Exact match on normalized name + team
        Optional<Player> sameTeam = playerRepo.findByNormalizedNameAndPreviousTeamIgnoreCase(norm, teamName);
        if (sameTeam.isPresent()) return sameTeam.get();

        // For unambiguous multi-word names (e.g., "Pawan Sehrawat", "Sachin Tanwar"), match globally
        // so moved players (previous_team != Season 11 team) keep a single unique identity!
        if (rawName.trim().contains(" ")) {
            List<Player> byName = playerRepo.findByNormalizedName(norm);
            if (byName.size() == 1) {
                return byName.get(0);
            }
        }
        return null;
    }

    public static String normalizeName(String raw) {
        if (raw == null) return "";
        return raw.toLowerCase(Locale.ROOT)
            .replaceAll("\\.", "")
            .replaceAll("[^a-z0-9 ]", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }

    private String slug(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}

