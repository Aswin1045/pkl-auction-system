package com.pklauction.service;

import com.pklauction.domain.*;
import com.pklauction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class PlayerImportService {

    private final PlayerRepository playerRepo;
    private final PlayerStatisticsRepository statsRepo;
    private final PlayerSeasonRepository seasonRepo;
    private final RatingService ratingService;
    private final MlClientService mlClientService;

    public PlayerImportService(
        PlayerRepository playerRepo,
        PlayerStatisticsRepository statsRepo,
        PlayerSeasonRepository seasonRepo,
        RatingService ratingService,
        MlClientService mlClientService
    ) {
        this.playerRepo = playerRepo;
        this.statsRepo = statsRepo;
        this.seasonRepo = seasonRepo;
        this.ratingService = ratingService;
        this.mlClientService = mlClientService;
    }

    public record ImportErrorRow(int rowNumber, String playerName, String reason) {}

    public record ImportSummaryDto(
        int totalRecords,
        int importedPlayers,
        int updatedPlayers,
        int duplicateSkipped,
        int invalidRecords,
        int missingImages,
        int missingStats,
        List<ImportErrorRow> errors
    ) {}

    @Transactional
    public ImportSummaryDto importJson(List<Map<String, Object>> records, String defaultSeason, String defaultCategory) {
        List<ImportErrorRow> errors = new ArrayList<>();
        int total = 0, imported = 0, updated = 0, duplicates = 0, invalid = 0, missingImg = 0, missingStats = 0;

        if (records == null || records.isEmpty()) {
            return new ImportSummaryDto(0, 0, 0, 0, 1, 0, 0,
                List.of(new ImportErrorRow(1, "", "JSON array is empty.")));
        }

        int rowNum = 0;
        for (Map<String, Object> raw : records) {
            rowNum++;
            if (raw == null || raw.isEmpty()) continue;
            total++;
            Map<String, String> row = new HashMap<>();
            for (Map.Entry<String, Object> e : raw.entrySet()) {
                if (e.getKey() == null) continue;
                String key = e.getKey().trim()
                    .replaceAll("([a-z])([A-Z])", "$1_$2")
                    .toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9_]", "_");
                row.put(key, e.getValue() == null ? "" : String.valueOf(e.getValue()).trim());
            }
            int[] counters = processRow(row, rowNum, defaultSeason, defaultCategory, errors);
            imported += counters[0];
            updated += counters[1];
            duplicates += counters[2];
            invalid += counters[3];
            missingImg += counters[4];
            missingStats += counters[5];
        }

        return new ImportSummaryDto(total, imported, updated, duplicates, invalid, missingImg, missingStats, errors);
    }

    @Transactional
    public ImportSummaryDto importCsv(MultipartFile file, String defaultSeason, String defaultCategory) {
        List<ImportErrorRow> errors = new ArrayList<>();
        int total = 0, imported = 0, updated = 0, duplicates = 0, invalid = 0, missingImg = 0, missingStats = 0;

        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                return new ImportSummaryDto(0, 0, 0, 0, 1, 0, 0,
                    List.of(new ImportErrorRow(1, "", "CSV file is empty or missing header row.")));
            }

            List<String> headers = parseCsvLine(headerLine).stream()
                .map(h -> h.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_"))
                .toList();

            String line;
            int rowNum = 1;
            while ((line = br.readLine()) != null) {
                rowNum++;
                if (line.isBlank()) continue;
                total++;
                List<String> cols = parseCsvLine(line);
                Map<String, String> row = new HashMap<>();
                for (int i = 0; i < headers.size() && i < cols.size(); i++) {
                    row.put(headers.get(i), cols.get(i).trim());
                }
                int[] counters = processRow(row, rowNum, defaultSeason, defaultCategory, errors);
                imported += counters[0];
                updated += counters[1];
                duplicates += counters[2];
                invalid += counters[3];
                missingImg += counters[4];
                missingStats += counters[5];
            }
        } catch (Exception ex) {
            errors.add(new ImportErrorRow(0, "", "Failed reading CSV: " + ex.getMessage()));
            invalid++;
        }

        return new ImportSummaryDto(total, imported, updated, duplicates, invalid, missingImg, missingStats, errors);
    }

    // Returns [imported, updated, duplicates, invalid, missingImg, missingStats]
    private int[] processRow(
        Map<String, String> row,
        int rowNum,
        String defaultSeason,
        String defaultCategory,
        List<ImportErrorRow> errors
    ) {
        int imported = 0, updated = 0, duplicates = 0, invalid = 0, missingImg = 0, missingStats = 0;

        String name = firstNonBlank(row, "player_name", "full_name", "name", "player");
        if (name.isBlank()) {
            errors.add(new ImportErrorRow(rowNum, "", "Missing player name."));
            return new int[]{0, 0, 0, 1, 0, 0};
        }

        String posRaw = firstNonBlank(row, "position", "role", "playing_position").toUpperCase(Locale.ROOT);
        Enums.Position position;
        if (posRaw.contains("ALL")) position = Enums.Position.ALL_ROUNDER;
        else if (posRaw.contains("DEF")) position = Enums.Position.DEFENDER;
        else if (posRaw.contains("RAID")) position = Enums.Position.RAIDER;
        else {
            errors.add(new ImportErrorRow(rowNum, name, "Invalid position: '" + posRaw + "' (expected RAIDER, DEFENDER, or ALL_ROUNDER)."));
            return new int[]{0, 0, 0, 1, 0, 0};
        }

        String team = firstNonBlank(row, "team", "team_name", "previous_team", "franchise");
        if (team.isBlank()) team = "Free Agent";
        String season = firstNonBlank(row, "season");
        if (season.isBlank()) season = (defaultSeason != null && !defaultSeason.isBlank()) ? defaultSeason : "Season 11";
        String rosterCat = firstNonBlank(row, "roster_category", "category_type");
        if (rosterCat.isBlank()) rosterCat = (defaultCategory != null && !defaultCategory.isBlank()) ? defaultCategory : "ACTIVE_SQUAD";
        String nat = firstNonBlank(row, "nationality", "country");
        if (nat.isBlank()) nat = "India";
        String imgUrl = firstNonBlank(row, "profile_image_url", "image_url", "photo_url");
        String srcUrl = firstNonBlank(row, "profile_source_url", "source_url");
        if (imgUrl.isBlank()) missingImg = 1;

        Integer age = parseIntOrNull(firstNonBlank(row, "age"));
        BigDecimal basePrice = parseBdOrDefault(firstNonBlank(row, "base_price", "base_price_lakhs"), BigDecimal.valueOf(13));
        BigDecimal soldPrice = parseBdOrNull(firstNonBlank(row, "sold_price", "historical_auction_price", "auction_price"));
        Integer matches = parseIntOrNull(firstNonBlank(row, "matches_played", "matches"));
        Integer raidPts = parseIntOrNull(firstNonBlank(row, "total_raid_points", "raid_points"));
        Integer tacklePts = parseIntOrNull(firstNonBlank(row, "total_tackle_points", "tackle_points"));
        boolean hasStats = matches != null && matches > 0;
        if (!hasStats) missingStats = 1;

        String norm = FullRosterInitializer.normalizeName(name);
        Optional<Player> existingOpt = playerRepo.findByNormalizedNameAndPreviousTeamIgnoreCase(norm, team);
        if (existingOpt.isEmpty() && name.contains(" ")) {
            List<Player> byNorm = playerRepo.findByNormalizedName(norm);
            if (byNorm.size() == 1) existingOpt = Optional.of(byNorm.get(0));
        }

        Player player;
        if (existingOpt.isPresent()) {
            player = existingOpt.get();
            if (seasonRepo.findByPlayerIdAndSeasonIgnoreCaseAndTeamNameIgnoreCase(player.getId(), season, team).isPresent()
                && !hasStats && imgUrl.isBlank()) {
                return new int[]{0, 0, 1, 0, missingImg, missingStats};
            }
            if (!imgUrl.isBlank() && (imgUrl.startsWith("https://") || imgUrl.startsWith("http://"))
                && (player.getProfileImageUrl() == null || player.getProfileImageUrl().isBlank())) {
                player.setProfileImageUrl(imgUrl);
            }
            if (!srcUrl.isBlank()) player.setProfileSourceUrl(srcUrl);
            if (age != null && age >= 16 && age <= 45) player.setAge(age);
            if (hasStats) player.setStatsVerified(true);
            player = playerRepo.save(player);
            updated = 1;
        } else {
            player = new Player();
            player.setPlayerKey(norm.replace(' ', '-') + "-" + System.currentTimeMillis() + "-" + rowNum);
            player.setPlayerName(name);
            player.setNormalizedName(norm);
            player.setNationality(nat);
            player.setAge(age != null && age >= 16 && age <= 45 ? age : null);
            player.setPosition(position);
            player.setCategory(firstNonBlank(row, "category").isBlank() ? "C" : firstNonBlank(row, "category"));
            player.setPreviousTeam(team);
            player.setBasePrice(basePrice);
            player.setHistoricalAuctionPrice(soldPrice);
            player.setHasVerifiedAuctionPrice(soldPrice != null);
            boolean validImg = !imgUrl.isBlank() && (imgUrl.startsWith("https://") || imgUrl.startsWith("http://"));
            player.setProfileImageUrl(validImg ? imgUrl : null);
            player.setProfileSourceUrl(srcUrl.isBlank() ? null : srcUrl);
            player.setActiveSeason(season);
            player.setRosterStatus(rosterCat);
            player.setStatsVerified(hasStats);
            player.setDataSource(Enums.DataSource.KAGGLE_IMPORT);
            player.setStatus(Enums.PlayerStatus.AVAILABLE);
            player = playerRepo.save(player);
            imported = 1;
        }

        if (seasonRepo.findByPlayerIdAndSeasonIgnoreCaseAndTeamNameIgnoreCase(player.getId(), season, team).isEmpty()) {
            PlayerSeason ps = new PlayerSeason();
            ps.setPlayer(player);
            ps.setSeason(season);
            ps.setTeamName(team);
            ps.setRosterCategory(rosterCat);
            ps.setPosition(position);
            ps.setBasePrice(basePrice);
            ps.setSoldPrice(soldPrice);
            ps.setSourceUrl(srcUrl.isBlank() ? null : srcUrl);
            ps.setDataSource(Enums.DataSource.KAGGLE_IMPORT);
            seasonRepo.save(ps);
        }

        if (hasStats) {
            final Player savedPlayer = player;
            PlayerStatistics s = statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(savedPlayer.getId())
                .orElseGet(() -> {
                    PlayerStatistics ns = new PlayerStatistics();
                    ns.setPlayer(savedPlayer);
                    return ns;
                });
            s.setSeason(season);
            s.setMatchesPlayed(matches);
            s.setTotalRaidPoints(raidPts != null ? raidPts : 0);
            s.setTotalTacklePoints(tacklePts != null ? tacklePts : 0);
            s.setSuccessfulRaids(parseIntOrDefault(firstNonBlank(row, "successful_raids"), 0));
            s.setSuccessfulTackles(parseIntOrDefault(firstNonBlank(row, "successful_tackles"), 0));
            s.setSuperRaids(parseIntOrDefault(firstNonBlank(row, "super_raids"), 0));
            s.setSuperTackles(parseIntOrDefault(firstNonBlank(row, "super_tackles"), 0));
            s.setRaidSuccessRate(parseBdOrDefault(firstNonBlank(row, "raid_success_rate"), BigDecimal.ZERO));
            s.setTackleSuccessRate(parseBdOrDefault(firstNonBlank(row, "tackle_success_rate"), BigDecimal.ZERO));
            s.setAverageRaidPoints(parseBdOrDefault(firstNonBlank(row, "average_raid_points"), BigDecimal.ZERO));
            s.setAverageTacklePoints(parseBdOrDefault(firstNonBlank(row, "average_tackle_points"), BigDecimal.ZERO));
            s.setDataSource(Enums.DataSource.KAGGLE_IMPORT);
            s = statsRepo.save(s);
            PlayerRating r = ratingService.calculateAndSave(player, s);
            mlClientService.refreshAndSavePrediction(player, s, r);
        }

        return new int[]{imported, updated, duplicates, invalid, missingImg, missingStats};
    }

    private String firstNonBlank(Map<String, String> row, String... keys) {
        for (String k : keys) {
            String v = row.get(k);
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }

    private Integer parseIntOrNull(String v) {
        if (v == null || v.isBlank()) return null;
        try { return Integer.parseInt(v.replaceAll("[^0-9-]", "")); } catch (Exception e) { return null; }
    }

    private int parseIntOrDefault(String v, int def) {
        Integer p = parseIntOrNull(v);
        return p != null ? Math.max(0, p) : def;
    }

    private BigDecimal parseBdOrNull(String v) {
        if (v == null || v.isBlank()) return null;
        try { return new BigDecimal(v.replaceAll("[^0-9.]", "")); } catch (Exception e) { return null; }
    }

    private BigDecimal parseBdOrDefault(String v, BigDecimal def) {
        BigDecimal p = parseBdOrNull(v);
        return p != null ? p : def;
    }

    private List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out;
    }
}

