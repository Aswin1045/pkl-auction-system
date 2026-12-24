package com.pklauction.service;

import com.pklauction.domain.*;
import com.pklauction.dto.PlayerDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class PlayerService {

    private final PlayerRepository playerRepo;
    private final PlayerStatisticsRepository statsRepo;
    private final PlayerRatingRepository ratingRepo;
    private final PlayerPredictionRepository predictionRepo;
    private final TeamSquadRepository squadRepo;
    private final PlayerSeasonRepository seasonRepo;
    private final RatingService ratingService;
    private final MlClientService mlClientService;

    public PlayerService(
        PlayerRepository playerRepo,
        PlayerStatisticsRepository statsRepo,
        PlayerRatingRepository ratingRepo,
        PlayerPredictionRepository predictionRepo,
        TeamSquadRepository squadRepo,
        PlayerSeasonRepository seasonRepo,
        RatingService ratingService,
        MlClientService mlClientService
    ) {
        this.playerRepo = playerRepo;
        this.statsRepo = statsRepo;
        this.ratingRepo = ratingRepo;
        this.predictionRepo = predictionRepo;
        this.squadRepo = squadRepo;
        this.seasonRepo = seasonRepo;
        this.ratingService = ratingService;
        this.mlClientService = mlClientService;
    }

    @Transactional(readOnly = true)
    public List<PlayerDtos.PlayerSummaryDto> listPlayers(
        String search,
        Enums.Position position,
        Enums.PlayerStatus status,
        String sortBy,
        String sortDir
    ) {
        return listPlayers(search, position, status, null, null, sortBy, sortDir);
    }

    @Transactional(readOnly = true)
    public List<PlayerDtos.PlayerSummaryDto> listPlayers(
        String search,
        Enums.Position position,
        Enums.PlayerStatus status,
        String season,
        String team,
        String sortBy,
        String sortDir
    ) {
        java.util.Set<Long> allowedIds = null;
        if ((season != null && !season.isBlank() && !season.equalsIgnoreCase("ALL"))
            || (team != null && !team.isBlank() && !team.equalsIgnoreCase("ALL"))) {
            allowedIds = seasonRepo.findAll().stream()
                .filter(ps -> season == null || season.isBlank() || season.equalsIgnoreCase("ALL")
                    || ps.getSeason().equalsIgnoreCase(season))
                .filter(ps -> team == null || team.isBlank() || team.equalsIgnoreCase("ALL")
                    || ps.getTeamName().equalsIgnoreCase(team))
                .map(ps -> ps.getPlayer().getId())
                .collect(java.util.stream.Collectors.toSet());
        }
        final java.util.Set<Long> idFilter = allowedIds;

        List<PlayerDtos.PlayerSummaryDto> list = playerRepo.findAll().stream()
            .filter(p -> idFilter == null || idFilter.contains(p.getId()))
            .filter(p -> search == null || search.isBlank()
                || p.getPlayerName().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))
                || (p.getPreviousTeam() != null && p.getPreviousTeam().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))
                || p.getNationality().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))
            .filter(p -> position == null || p.getPosition() == position)
            .filter(p -> status == null || p.getStatus() == status)
            .map(this::toSummaryDto)
            .toList();

        Comparator<PlayerDtos.PlayerSummaryDto> cmp = switch (sortBy != null ? sortBy.toLowerCase(Locale.ROOT) : "rating") {
            case "name" -> Comparator.comparing(PlayerDtos.PlayerSummaryDto::playerName, String.CASE_INSENSITIVE_ORDER);
            case "price" -> Comparator.comparing(PlayerDtos.PlayerSummaryDto::basePrice);
            case "predicted" -> Comparator.comparing(p ->
                p.prediction() != null ? p.prediction().predictedPrice() : p.basePrice());
            case "age" -> Comparator.comparing(p -> p.age() != null ? p.age() : 99);
            default -> Comparator.comparing(p ->
                p.rating() != null ? p.rating().overallRating() : java.math.BigDecimal.ZERO);
        };
        if (!"asc".equalsIgnoreCase(sortDir)) {
            cmp = cmp.reversed();
        }
        return list.stream().sorted(cmp).toList();
    }

    @Transactional(readOnly = true)
    public PlayerDtos.PlayerSummaryDto getPlayer(Long id) {
        Player p = playerRepo.findById(id)
            .orElseThrow(() -> ApiException.notFound("Player not found: " + id));
        return toSummaryDto(p);
    }

    @Transactional(readOnly = true)
    public List<PlayerDtos.PlayerStatsDto> getPlayerStatistics(Long id) {
        if (!playerRepo.existsById(id)) {
            throw ApiException.notFound("Player not found: " + id);
        }
        return statsRepo.findByPlayerIdOrderByUpdatedAtDesc(id).stream()
            .map(PlayerService::toStatsDto)
            .toList();
    }

    @Transactional
    public PlayerDtos.PlayerSummaryDto createPlayer(PlayerDtos.CreateOrUpdatePlayerRequest req) {
        Player p = new Player();
        applyPlayerFields(p, req);
        p.setPlayerKey(slugify(req.playerName()) + "-" + System.currentTimeMillis());
        p = playerRepo.save(p);

        PlayerStatistics stats = new PlayerStatistics();
        stats.setPlayer(p);
        stats.setDataSource(req.dataSource() != null ? req.dataSource() : Enums.DataSource.DEMONSTRATION_DATA);
        stats = statsRepo.save(stats);

        PlayerRating rating = ratingService.calculateAndSave(p, stats);
        mlClientService.refreshAndSavePrediction(p, stats, rating);
        return toSummaryDto(p);
    }

    @Transactional
    public PlayerDtos.PlayerSummaryDto updatePlayer(Long id, PlayerDtos.CreateOrUpdatePlayerRequest req) {
        Player p = playerRepo.findById(id)
            .orElseThrow(() -> ApiException.notFound("Player not found: " + id));
        applyPlayerFields(p, req);
        p = playerRepo.save(p);
        PlayerStatistics stats = statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(id).orElse(null);
        PlayerRating rating = ratingService.calculateAndSave(p, stats);
        mlClientService.refreshAndSavePrediction(p, stats, rating);
        return toSummaryDto(p);
    }

    @Transactional
    public PlayerDtos.PlayerSummaryDto updateStatistics(Long id, PlayerDtos.UpdateStatsRequest req) {
        Player p = playerRepo.findById(id)
            .orElseThrow(() -> ApiException.notFound("Player not found: " + id));
        PlayerStatistics stats = statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(id)
            .orElseGet(() -> {
                PlayerStatistics s = new PlayerStatistics();
                s.setPlayer(p);
                return s;
            });
        if (req.season() != null && !req.season().isBlank()) stats.setSeason(req.season());
        stats.setMatchesPlayed(req.matchesPlayed());
        stats.setTotalRaidPoints(req.totalRaidPoints());
        stats.setTotalTacklePoints(req.totalTacklePoints());
        stats.setSuccessfulRaids(req.successfulRaids());
        stats.setUnsuccessfulRaids(req.unsuccessfulRaids());
        stats.setSuccessfulTackles(req.successfulTackles());
        stats.setSuperRaids(req.superRaids());
        stats.setSuperTackles(req.superTackles());
        stats.setRaidSuccessRate(req.raidSuccessRate());
        stats.setTackleSuccessRate(req.tackleSuccessRate());
        stats.setAverageRaidPoints(req.averageRaidPoints());
        stats.setAverageTacklePoints(req.averageTacklePoints());
        stats.setConsistencyInput(req.consistencyInput());
        if (req.dataSource() != null) stats.setDataSource(req.dataSource());
        stats.setUpdatedAt(Instant.now());
        stats = statsRepo.save(stats);

        PlayerRating rating = ratingService.calculateAndSave(p, stats);
        mlClientService.refreshAndSavePrediction(p, stats, rating);
        return toSummaryDto(p);
    }

    @Transactional
    public void deletePlayer(Long id) {
        if (!playerRepo.existsById(id)) {
            throw ApiException.notFound("Player not found: " + id);
        }
        playerRepo.deleteById(id);
    }

    public PlayerDtos.PlayerSummaryDto toSummaryDto(Player p) {
        PlayerStatistics stats = statsRepo.findFirstByPlayerIdOrderByUpdatedAtDesc(p.getId()).orElse(null);
        PlayerRating rating = ratingRepo.findByPlayerId(p.getId()).orElse(null);
        PlayerPrediction pred = predictionRepo.findByPlayerId(p.getId()).orElse(null);
        String currentTeam = squadRepo.findByPlayerId(p.getId())
            .map(s -> s.getTeam().getTeamName())
            .orElse(null);

        PlayerDtos.PlayerPredictionDto predDto = pred == null ? null : new PlayerDtos.PlayerPredictionDto(
            p.getId(),
            pred.getPredictedPrice(),
            pred.getPriceRangeLow(),
            pred.getPriceRangeHigh(),
            pred.getUncertaintyStd(),
            pred.getBestModel(),
            pred.getPredictionMode(),
            mlClientService.parseMap(pred.getModelBreakdownJson()),
            mlClientService.parseList(pred.getFeatureImportanceJson()),
            pred.getExpectedRaidPointsSeason(),
            pred.getExpectedTacklePointsSeason(),
            pred.getExpectedOverallScore(),
            pred.getPerformanceCategory(),
            pred.getDataHonestyNotice(),
            pred.getProvenanceLabel(),
            pred.getUpdatedAt()
        );

        return new PlayerDtos.PlayerSummaryDto(
            p.getId(),
            p.getPlayerKey(),
            p.getPlayerName(),
            p.getProfileImageUrl(),
            p.getImageSourceNote(),
            p.getAge(),
            p.getNationality(),
            com.pklauction.config.SquadRulesConfig.isForeignPlayer(p) ? "FOREIGN" : "INDIAN",
            p.getPosition(),
            p.getCategory(),
            p.getPreviousTeam(),
            p.getBasePrice(),
            p.getHistoricalAuctionPrice(),
            p.isHasVerifiedAuctionPrice(),
            p.getDataSource(),
            p.getStatus(),
            p.getStrengths(),
            p.getWeaknesses(),
            p.getNotes(),
            p.getProfileSourceUrl(),
            p.getActiveSeason(),
            p.getRosterStatus(),
            p.isStatsVerified(),
            toStatsDto(stats),
            RatingService.toDto(rating),
            predDto,
            currentTeam
        );
    }

    public static PlayerDtos.PlayerStatsDto toStatsDto(PlayerStatistics s) {
        if (s == null) return null;
        return new PlayerDtos.PlayerStatsDto(
            s.getId(),
            s.getSeason(),
            s.getMatchesPlayed(),
            s.getTotalRaidPoints(),
            s.getTotalTacklePoints(),
            s.getSuccessfulRaids(),
            s.getUnsuccessfulRaids(),
            s.getSuccessfulTackles(),
            s.getSuperRaids(),
            s.getSuperTackles(),
            s.getRaidSuccessRate(),
            s.getTackleSuccessRate(),
            s.getAverageRaidPoints(),
            s.getAverageTacklePoints(),
            s.getConsistencyInput(),
            s.getDataSource(),
            s.getUpdatedAt()
        );
    }

    private void applyPlayerFields(Player p, PlayerDtos.CreateOrUpdatePlayerRequest req) {
        p.setPlayerName(req.playerName().trim());
        p.setNormalizedName(FullRosterInitializer.normalizeName(req.playerName()));
        String img = req.profileImageUrl() != null ? req.profileImageUrl().trim() : null;
        p.setProfileImageUrl(img != null && !img.isEmpty() ? img : null);
        p.setImageSourceNote(req.imageSourceNote());
        p.setAge(req.age());
        p.setNationality(req.nationality().trim());
        p.setPosition(req.position());
        p.setCategory(req.category() != null && !req.category().isBlank() ? req.category().trim() : "B");
        p.setPreviousTeam(req.previousTeam());
        p.setBasePrice(req.basePrice());
        p.setHistoricalAuctionPrice(req.historicalAuctionPrice());
        if (req.hasVerifiedAuctionPrice() != null) {
            p.setHasVerifiedAuctionPrice(req.hasVerifiedAuctionPrice());
        }
        if (req.dataSource() != null) {
            p.setDataSource(req.dataSource());
        }
        p.setStrengths(req.strengths());
        p.setWeaknesses(req.weaknesses());
        p.setNotes(req.notes());
    }

    private String slugify(String input) {
        return input.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}

