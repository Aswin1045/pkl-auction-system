package com.pklauction.controller;

import com.pklauction.config.SquadRulesConfig;
import com.pklauction.domain.Enums;
import com.pklauction.domain.Player;
import com.pklauction.domain.PlayerSeason;
import com.pklauction.repository.PlayerRepository;
import com.pklauction.repository.PlayerSeasonRepository;
import com.pklauction.service.FullRosterInitializer;
import com.pklauction.service.PlayerImportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class DashboardAndImportController {

    private final PlayerRepository playerRepo;
    private final PlayerSeasonRepository seasonRepo;
    private final PlayerImportService importService;

    public DashboardAndImportController(
        PlayerRepository playerRepo,
        PlayerSeasonRepository seasonRepo,
        PlayerImportService importService
    ) {
        this.playerRepo = playerRepo;
        this.seasonRepo = seasonRepo;
        this.importService = importService;
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> getSummary(@RequestParam(required = false) String season) {
        List<String> availableSeasons = seasonRepo.findDistinctSeasons();
        String selected = (season == null || season.isBlank() || season.equalsIgnoreCase("ALL"))
            ? "ALL"
            : season;

        long totalUnique = playerRepo.count();
        long activeCount = playerRepo.countByRosterStatus("ACTIVE_SQUAD");
        long missingImages = playerRepo.countByProfileImageUrlIsNull();
        long statsVerified = playerRepo.countByStatsVerifiedTrue();
        long available = playerRepo.countByStatus(Enums.PlayerStatus.AVAILABLE);
        long sold = playerRepo.countByStatus(Enums.PlayerStatus.SOLD);

        long raiders, defenders, allRounders;
        Map<String, Long> teamCounts = new TreeMap<>();
        long historicalSeasonRecords = seasonRepo.findAll().stream()
            .filter(ps -> "HISTORICAL".equalsIgnoreCase(ps.getRosterCategory()))
            .count();

        if ("ALL".equals(selected)) {
            raiders = playerRepo.countByPosition(Enums.Position.RAIDER);
            defenders = playerRepo.countByPosition(Enums.Position.DEFENDER);
            allRounders = playerRepo.countByPosition(Enums.Position.ALL_ROUNDER);
            List<PlayerSeason> activeRows = seasonRepo.findBySeasonIgnoreCase("Season 11");
            for (PlayerSeason ps : activeRows) {
                teamCounts.merge(ps.getTeamName(), 1L, Long::sum);
            }
        } else {
            List<PlayerSeason> rows = seasonRepo.findBySeasonIgnoreCase(selected);
            raiders = rows.stream().filter(r -> r.getPosition() == Enums.Position.RAIDER).count();
            defenders = rows.stream().filter(r -> r.getPosition() == Enums.Position.DEFENDER).count();
            allRounders = rows.stream().filter(r -> r.getPosition() == Enums.Position.ALL_ROUNDER).count();
            teamCounts = rows.stream()
                .collect(Collectors.groupingBy(PlayerSeason::getTeamName, TreeMap::new, Collectors.counting()));
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("selectedSeason", selected);
        out.put("latestVerifiedSeason", "Season 11 (2024)");
        out.put("availableSeasons", availableSeasons);
        out.put("totalUniquePlayers", totalUnique);
        out.put("activeSeasonPlayers", activeCount);
        out.put("historicalPlayers", historicalSeasonRecords);
        out.put("raidersCount", raiders);
        out.put("defendersCount", defenders);
        out.put("allRoundersCount", allRounders);
        out.put("availableForAuction", available);
        out.put("soldPlayers", sold);
        out.put("missingImageCount", missingImages);
        out.put("statsVerifiedCount", statsVerified);
        out.put("teamCounts", teamCounts);
        return out;
    }

    @GetMapping("/players/{id}/seasons")
    public List<Map<String, Object>> getPlayerSeasons(@PathVariable Long id) {
        return seasonRepo.findByPlayerIdOrderBySeasonDesc(id).stream()
            .map(ps -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("season", ps.getSeason());
                m.put("teamName", ps.getTeamName());
                m.put("rosterCategory", ps.getRosterCategory());
                m.put("position", ps.getPosition());
                m.put("basePrice", ps.getBasePrice());
                m.put("soldPrice", ps.getSoldPrice());
                m.put("sourceUrl", ps.getSourceUrl());
                m.put("dataSource", ps.getDataSource());
                return m;
            }).toList();
    }

    @PostMapping("/admin/import/players")
    @PreAuthorize("hasRole('ADMIN')")
    public PlayerImportService.ImportSummaryDto importCsv(
        @RequestParam("file") MultipartFile file,
        @RequestParam(defaultValue = "Season 11") String season,
        @RequestParam(defaultValue = "ACTIVE_SQUAD") String rosterCategory
    ) {
        return importService.importCsv(file, season, rosterCategory);
    }

    @PostMapping("/admin/import/players/json")
    @PreAuthorize("hasRole('ADMIN')")
    public PlayerImportService.ImportSummaryDto importJson(
        @RequestBody List<Map<String, Object>> records,
        @RequestParam(defaultValue = "Season 11") String season,
        @RequestParam(defaultValue = "ACTIVE_SQUAD") String rosterCategory
    ) {
        return importService.importJson(records, season, rosterCategory);
    }

    @GetMapping("/admin/data-quality-report")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> dataQualityReport() {
        List<Player> all = playerRepo.findAll();
        long indian = all.stream().filter(p -> !SquadRulesConfig.isForeignPlayer(p)).count();
        long foreign = all.size() - indian;

        List<Map<String, Object>> missingPhotos = new ArrayList<>();
        List<Map<String, Object>> missingStats = new ArrayList<>();
        Map<String, List<String>> seenNames = new HashMap<>();

        for (Player p : all) {
            String norm = p.getNormalizedName() != null ? p.getNormalizedName() : FullRosterInitializer.normalizeName(p.getPlayerName());
            seenNames.computeIfAbsent(norm, k -> new ArrayList<>()).add(p.getPlayerName() + " (" + p.getPreviousTeam() + ")");

            if (p.getProfileImageUrl() == null || p.getProfileImageUrl().isBlank()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", p.getId());
                m.put("playerName", p.getPlayerName());
                m.put("team", p.getPreviousTeam());
                m.put("position", p.getPosition());
                m.put("nationality", p.getNationality());
                m.put("profileSourceUrl", p.getProfileSourceUrl());
                missingPhotos.add(m);
            }
            if (!p.isStatsVerified()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", p.getId());
                m.put("playerName", p.getPlayerName());
                m.put("team", p.getPreviousTeam());
                m.put("position", p.getPosition());
                m.put("nationality", p.getNationality());
                missingStats.add(m);
            }
        }

        List<Map<String, Object>> sharedNames = seenNames.entrySet().stream()
            .filter(e -> e.getValue().size() > 1)
            .map(e -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("normalizedName", e.getKey());
                m.put("entries", e.getValue());
                return m;
            }).toList();

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalUniquePlayers", all.size());
        report.put("indianPlayersCount", indian);
        report.put("foreignPlayersCount", foreign);
        report.put("withPhotoCount", all.size() - missingPhotos.size());
        report.put("missingPhotoCount", missingPhotos.size());
        report.put("withStatsCount", all.size() - missingStats.size());
        report.put("missingStatsCount", missingStats.size());
        report.put("sharedNameDisambiguatedCount", sharedNames.size());
        report.put("sharedNames", sharedNames);
        report.put("missingPhotos", missingPhotos);
        report.put("missingStats", missingStats);
        return report;
    }

    public record ImageMappingItem(String playerName, String team, String imageUrl, String sourceNote, String profileSourceUrl) {}

    @PostMapping("/admin/import/images")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> importImages(@RequestBody List<ImageMappingItem> mappings) {
        int matched = 0, unmatched = 0, invalidUrls = 0;
        List<String> unmatchedNames = new ArrayList<>();

        for (ImageMappingItem item : mappings) {
            if (item.playerName() == null || item.playerName().isBlank()) continue;
            if (item.imageUrl() == null || (!item.imageUrl().startsWith("https://") && !item.imageUrl().startsWith("http://"))) {
                invalidUrls++;
                continue;
            }
            String norm = FullRosterInitializer.normalizeName(item.playerName());
            Optional<Player> target = Optional.empty();
            if (item.team() != null && !item.team().isBlank()) {
                target = playerRepo.findByNormalizedNameAndPreviousTeamIgnoreCase(norm, item.team().trim());
            }
            if (target.isEmpty() && item.playerName().trim().contains(" ")) {
                List<Player> byNorm = playerRepo.findByNormalizedName(norm);
                if (byNorm.size() == 1) target = Optional.of(byNorm.get(0));
            }
            if (target.isPresent()) {
                Player p = target.get();
                p.setProfileImageUrl(item.imageUrl().trim());
                p.setImageSourceNote(item.sourceNote() != null && !item.sourceNote().isBlank()
                    ? item.sourceNote().trim() : "Verified profile image URL");
                if (item.profileSourceUrl() != null && !item.profileSourceUrl().isBlank()) {
                    p.setProfileSourceUrl(item.profileSourceUrl().trim());
                }
                playerRepo.save(p);
                matched++;
            } else {
                unmatched++;
                unmatchedNames.add(item.playerName() + (item.team() != null ? " (" + item.team() + ")" : ""));
            }
        }

        return Map.of(
            "totalSubmitted", mappings.size(),
            "matched", matched,
            "unmatched", unmatched,
            "invalidUrls", invalidUrls,
            "unmatchedNames", unmatchedNames
        );
    }
}

