package com.pklauction.service;

import com.pklauction.domain.*;
import com.pklauction.dto.AuctionDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class AuctionService {

    private final AuctionRepository auctionRepo;
    private final AuctionPlayerRepository auctionPlayerRepo;
    private final PlayerRepository playerRepo;
    private final TeamRepository teamRepo;
    private final BidRepository bidRepo;
    private final TeamSquadRepository squadRepo;
    private final AuctionResultRepository resultRepo;
    private final UserRepository userRepo;
    private final PlayerService playerService;
    private final TeamService teamService;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final com.pklauction.config.SquadRulesConfig squadRules;

    public AuctionService(
        AuctionRepository auctionRepo,
        AuctionPlayerRepository auctionPlayerRepo,
        PlayerRepository playerRepo,
        TeamRepository teamRepo,
        BidRepository bidRepo,
        TeamSquadRepository squadRepo,
        AuctionResultRepository resultRepo,
        UserRepository userRepo,
        PlayerService playerService,
        TeamService teamService,
        NotificationService notificationService,
        SimpMessagingTemplate messagingTemplate,
        com.pklauction.config.SquadRulesConfig squadRules
    ) {
        this.auctionRepo = auctionRepo;
        this.auctionPlayerRepo = auctionPlayerRepo;
        this.playerRepo = playerRepo;
        this.teamRepo = teamRepo;
        this.bidRepo = bidRepo;
        this.squadRepo = squadRepo;
        this.resultRepo = resultRepo;
        this.userRepo = userRepo;
        this.playerService = playerService;
        this.teamService = teamService;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
        this.squadRules = squadRules;
    }

    @Transactional(readOnly = true)
    public List<AuctionDtos.AuctionStateDto> listAuctions() {
        return auctionRepo.findAllByOrderByCreatedAtDesc().stream()
            .map(this::buildStateDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public AuctionDtos.AuctionStateDto getAuctionState(Long auctionId) {
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        return buildStateDto(auction);
    }

    @Transactional(readOnly = true)
    public List<AuctionDtos.AuctionResultDto> getAllResults() {
        return resultRepo.findAllByOrderByDecidedAtDesc().stream()
            .map(this::toResultDto)
            .toList();
    }

    @Transactional
    public AuctionDtos.AuctionStateDto createAuction(AuctionDtos.CreateAuctionRequest req) {
        Auction auction = new Auction();
        auction.setTitle(req.title().trim());
        auction.setSeason(req.season() != null && !req.season().isBlank() ? req.season().trim() : "Season 12 Demo");
        auction.setBidIncrement(req.bidIncrement());
        auction.setTimerSeconds(req.timerSeconds());
        auction.setAiDraftModeEnabled(Boolean.TRUE.equals(req.aiDraftModeEnabled()));
        auction.setStatus(Enums.AuctionStatus.DRAFT);
        auction = auctionRepo.save(auction);

        List<Player> playersToQueue;
        if (req.playerIds() != null && !req.playerIds().isEmpty()) {
            playersToQueue = playerRepo.findAllById(req.playerIds()).stream()
                .filter(p -> !squadRepo.existsByPlayerId(p.getId()))
                .toList();
        } else {
            playersToQueue = playerRepo.findAll().stream()
                .filter(p -> !squadRepo.existsByPlayerId(p.getId()))
                .sorted(Comparator.comparing(Player::getId))
                .toList();
        }

        int order = 1;
        for (Player p : playersToQueue) {
            AuctionPlayer lot = new AuctionPlayer();
            lot.setAuction(auction);
            lot.setPlayer(p);
            lot.setLotOrder(order++);
            lot.setBasePrice(p.getBasePrice());
            lot.setCurrentBid(BigDecimal.ZERO);
            lot.setStatus(Enums.LotStatus.QUEUED);
            auctionPlayerRepo.save(lot);
        }

        notificationService.publish("AUCTION_CREATED", "New Auction Created",
            auction.getTitle() + " queued with " + (order - 1) + " players.");
        return buildStateDto(auction);
    }

    @Transactional
    public AuctionDtos.AuctionStateDto startAuction(Long auctionId) {
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        if (auction.getStatus() == Enums.AuctionStatus.COMPLETED) {
            throw ApiException.conflict("Auction is already completed.");
        }
        auction.setStatus(Enums.AuctionStatus.LIVE);
        if (auction.getStartedAt() == null) {
            auction.setStartedAt(Instant.now());
        }
        auction = auctionRepo.save(auction);

        // Auto-introduce first player if no active lot exists
        if (auctionPlayerRepo.findByAuctionIdAndStatus(auctionId, Enums.LotStatus.LIVE).isEmpty()) {
            introduceNextPlayerInternal(auction);
        }

        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        broadcast(auctionId, "AUCTION_STARTED", "Auction is now LIVE!", state);
        return state;
    }

    @Transactional
    public AuctionDtos.AuctionStateDto pauseOrToggleDraft(Long auctionId, Boolean aiDraftMode, Enums.AuctionStatus status) {
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        if (aiDraftMode != null) auction.setAiDraftModeEnabled(aiDraftMode);
        if (status != null) {
            auction.setStatus(status);
            if (status == Enums.AuctionStatus.COMPLETED) auction.setEndedAt(Instant.now());
        }
        auction = auctionRepo.save(auction);
        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        broadcast(auctionId, "AUCTION_CONFIG_UPDATED", "Auction settings updated.", state);
        return state;
    }

    @Transactional
    public AuctionDtos.AuctionStateDto nextPlayer(Long auctionId) {
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        if (auction.getStatus() != Enums.AuctionStatus.LIVE) {
            auction.setStatus(Enums.AuctionStatus.LIVE);
            if (auction.getStartedAt() == null) auction.setStartedAt(Instant.now());
        }

        if (auctionPlayerRepo.findByAuctionIdAndStatus(auctionId, Enums.LotStatus.LIVE).isPresent()) {
            throw ApiException.conflict("Close the current live player (Sold or Unsold) before moving to the next player.");
        }

        AuctionPlayer introduced = introduceNextPlayerInternal(auction);
        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        String msg = introduced != null
            ? "Now on the block: " + introduced.getPlayer().getPlayerName()
            : "All players completed! Auction closed.";
        broadcast(auctionId, introduced != null ? "PLAYER_INTRODUCED" : "AUCTION_COMPLETED", msg, state);
        return state;
    }

    private AuctionPlayer introduceNextPlayerInternal(Auction auction) {
        AuctionPlayer next = auctionPlayerRepo
            .findFirstByAuctionIdAndStatusOrderByLotOrderAsc(auction.getId(), Enums.LotStatus.QUEUED)
            .orElse(null);

        if (next == null) {
            auction.setStatus(Enums.AuctionStatus.COMPLETED);
            auction.setEndedAt(Instant.now());
            auction.setCurrentAuctionPlayerId(null);
            auctionRepo.save(auction);
            notificationService.publish("AUCTION_COMPLETED", "Auction Completed", auction.getTitle() + " has ended.");
            return null;
        }

        next.setStatus(Enums.LotStatus.LIVE);
        next.setCurrentBid(BigDecimal.ZERO);
        next.setHighestTeam(null);
        next.setLotEndsAt(Instant.now().plusSeconds(auction.getTimerSeconds()));
        next = auctionPlayerRepo.save(next);

        Player p = next.getPlayer();
        p.setStatus(Enums.PlayerStatus.IN_AUCTION);
        playerRepo.save(p);

        auction.setCurrentAuctionPlayerId(next.getId());
        auctionRepo.save(auction);
        notificationService.publish("PLAYER_INTRODUCED", "On the Block",
            p.getPlayerName() + " (" + p.getPosition() + ") — Base ₹" + next.getBasePrice() + "L");
        return next;
    }

    /**
     * Transactional live bid placement with pessimistic locks on both the lot and team.
     * Enforces:
     * - Auction is LIVE
     * - Lot is LIVE (not closed/sold/unsold)
     * - Player not already purchased
     * - Bid meets base price (first bid) or currentBid + bidIncrement (subsequent)
     * - Team remaining purse covers the bid
     * - Team squad is not full
     */
    @Transactional
    public AuctionDtos.AuctionStateDto placeBid(AuctionDtos.PlaceBidRequest req, String actorEmail) {
        Auction auction = auctionRepo.findById(req.auctionId())
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + req.auctionId()));
        if (auction.getStatus() != Enums.AuctionStatus.LIVE) {
            throw ApiException.conflict("Bidding rejected: Auction is not LIVE (status: " + auction.getStatus() + ").");
        }

        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(req.auctionPlayerId())
            .orElseThrow(() -> ApiException.notFound("Auction lot not found: " + req.auctionPlayerId()));
        if (!lot.getAuction().getId().equals(auction.getId())) {
            throw ApiException.badRequest("Lot does not belong to the specified auction.");
        }
        if (lot.getStatus() != Enums.LotStatus.LIVE) {
            throw ApiException.conflict("Bidding closed for " + lot.getPlayer().getPlayerName() + " (status: " + lot.getStatus() + ").");
        }
        if (lot.getLotEndsAt() != null && Instant.now().isAfter(lot.getLotEndsAt())) {
            throw ApiException.conflict("Bidding time has expired for " + lot.getPlayer().getPlayerName() + ".");
        }
        if (squadRepo.existsByPlayerId(lot.getPlayer().getId())) {
            throw ApiException.conflict("Player has already been purchased.");
        }

        Team team = teamRepo.findByIdForUpdate(req.teamId())
            .orElseThrow(() -> ApiException.notFound("Team not found: " + req.teamId()));

        List<TeamSquad> teamMembers = squadRepo.findByTeamIdOrderByPurchasePriceDesc(team.getId());
        int foreignCount = (int) teamMembers.stream()
            .filter(ts -> com.pklauction.config.SquadRulesConfig.isForeignPlayer(ts.getPlayer())).count();
        squadRules.validateBidOrPurchase(team.getTeamName(), teamMembers.size(), foreignCount, lot.getPlayer());

        BigDecimal minRequired = lot.getHighestTeam() == null
            ? lot.getBasePrice()
            : lot.getCurrentBid().add(auction.getBidIncrement());

        if (req.amount().compareTo(minRequired) < 0) {
            throw ApiException.badRequest(
                "Invalid bid: Minimum valid bid is ₹" + minRequired + "L (received ₹" + req.amount() + "L)."
            );
        }

        if (req.amount().compareTo(team.getRemainingPurse()) > 0) {
            throw ApiException.badRequest(
                "Insufficient purse: " + team.getTeamName() + " only has ₹" + team.getRemainingPurse() + "L remaining."
            );
        }

        if (lot.getHighestTeam() != null && lot.getHighestTeam().getId().equals(team.getId())) {
            throw ApiException.badRequest(team.getTeamName() + " already holds the highest valid bid.");
        }

        User actor = actorEmail != null ? userRepo.findByEmailIgnoreCase(actorEmail).orElse(null) : null;

        Bid bid = new Bid();
        bid.setAuction(auction);
        bid.setAuctionPlayer(lot);
        bid.setPlayer(lot.getPlayer());
        bid.setTeam(team);
        bid.setPlacedByUser(actor);
        bid.setAmount(req.amount());
        bid.setValid(true);
        bid.setPlacedAt(Instant.now());
        bidRepo.save(bid);

        lot.setCurrentBid(req.amount());
        lot.setHighestTeam(team);
        // Reset countdown to full configured bid window when a valid bid arrives
        lot.setLotEndsAt(Instant.now().plusSeconds(Math.max(10, auction.getTimerSeconds())));
        auctionPlayerRepo.save(lot);

        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        broadcast(auction.getId(), "BID_PLACED",
            team.getTeamName() + " bids ₹" + req.amount() + "L for " + lot.getPlayer().getPlayerName(), state);
        return state;
    }

    /**
     * Mode 1: REAL AUCTION WINNER.
     * Highest valid bid wins strictly. Player ratings/AI NEVER override this.
     */
    @Transactional
    public AuctionDtos.AuctionStateDto declareSold(Long auctionId) {
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        AuctionPlayer liveRef = auctionPlayerRepo.findByAuctionIdAndStatus(auctionId, Enums.LotStatus.LIVE)
            .orElseThrow(() -> ApiException.conflict("No live player currently on the block."));
        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(liveRef.getId())
            .orElseThrow(() -> ApiException.notFound("Lot not found"));

        if (lot.getHighestTeam() == null || lot.getCurrentBid().compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("Cannot declare SOLD with no valid bids. Use UNSOLD instead.");
        }
        if (squadRepo.existsByPlayerId(lot.getPlayer().getId())) {
            throw ApiException.conflict("Duplicate purchase blocked: player already belongs to a squad.");
        }

        Team winner = teamRepo.findByIdForUpdate(lot.getHighestTeam().getId())
            .orElseThrow(() -> ApiException.notFound("Winning team not found"));
        BigDecimal finalPrice = lot.getCurrentBid();
        if (finalPrice.compareTo(winner.getRemainingPurse()) > 0) {
            throw ApiException.conflict("Winning team purse no longer covers the final bid.");
        }

        Player player = lot.getPlayer();
        List<TeamSquad> winnerMembers = squadRepo.findByTeamIdOrderByPurchasePriceDesc(winner.getId());
        int winnerForeign = (int) winnerMembers.stream()
            .filter(ts -> com.pklauction.config.SquadRulesConfig.isForeignPlayer(ts.getPlayer())).count();
        squadRules.validateBidOrPurchase(winner.getTeamName(), winnerMembers.size(), winnerForeign, player);

        winner.setRemainingPurse(winner.getRemainingPurse().subtract(finalPrice));
        winner.setTotalSpending(winner.getTotalSpending().add(finalPrice));
        teamRepo.save(winner);

        player.setStatus(Enums.PlayerStatus.SOLD);
        playerRepo.save(player);

        lot.setStatus(Enums.LotStatus.SOLD);
        lot.setLotEndsAt(null);
        auctionPlayerRepo.save(lot);

        TeamSquad squad = new TeamSquad();
        squad.setTeam(winner);
        squad.setPlayer(player);
        squad.setAuction(auction);
        squad.setPurchasePrice(finalPrice);
        squad.setAcquisitionMode(Enums.DecisionMode.REAL_AUCTION);
        squadRepo.save(squad);

        AuctionResult result = new AuctionResult();
        result.setAuction(auction);
        result.setAuctionPlayer(lot);
        result.setPlayer(player);
        result.setWinningTeam(winner);
        result.setFinalPrice(finalPrice);
        result.setOutcome(Enums.AuctionOutcome.SOLD);
        result.setDecisionMode(Enums.DecisionMode.REAL_AUCTION);
        result.setNotes("Sold to highest valid bidder in live auction.");
        resultRepo.save(result);

        auction.setCurrentAuctionPlayerId(null);
        auctionRepo.save(auction);

        String msg = "SOLD! " + player.getPlayerName() + " → " + winner.getTeamName() + " for ₹" + finalPrice + "L";
        notificationService.publish("PLAYER_SOLD", "Player Sold", msg);

        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        broadcast(auctionId, "PLAYER_SOLD", msg, state);
        return state;
    }

    @Transactional
    public AuctionDtos.AuctionStateDto declareUnsold(Long auctionId) {
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        AuctionPlayer liveRef = auctionPlayerRepo.findByAuctionIdAndStatus(auctionId, Enums.LotStatus.LIVE)
            .orElseThrow(() -> ApiException.conflict("No live player currently on the block."));
        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(liveRef.getId())
            .orElseThrow(() -> ApiException.notFound("Lot not found"));

        Player player = lot.getPlayer();
        player.setStatus(Enums.PlayerStatus.UNSOLD);
        playerRepo.save(player);

        lot.setStatus(Enums.LotStatus.UNSOLD);
        lot.setLotEndsAt(null);
        auctionPlayerRepo.save(lot);

        AuctionResult result = new AuctionResult();
        result.setAuction(auction);
        result.setAuctionPlayer(lot);
        result.setPlayer(player);
        result.setWinningTeam(null);
        result.setFinalPrice(BigDecimal.ZERO);
        result.setOutcome(Enums.AuctionOutcome.UNSOLD);
        result.setDecisionMode(Enums.DecisionMode.REAL_AUCTION);
        result.setNotes("Closed without a winning bid.");
        resultRepo.save(result);

        auction.setCurrentAuctionPlayerId(null);
        auctionRepo.save(auction);

        String msg = "UNSOLD: " + player.getPlayerName();
        notificationService.publish("PLAYER_UNSOLD", "Player Unsold", msg);

        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        broadcast(auctionId, "PLAYER_UNSOLD", msg, state);
        return state;
    }

    @Transactional
    public AuctionDtos.AuctionStateDto updateTimer(Long auctionId, int timerSeconds) {
        if (timerSeconds < 10 || timerSeconds > 300) {
            throw ApiException.badRequest("Bid time per player must be between 10 and 300 seconds.");
        }
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        auction.setTimerSeconds(timerSeconds);
        auctionRepo.save(auction);

        auctionPlayerRepo.findByAuctionIdAndStatus(auctionId, Enums.LotStatus.LIVE)
            .ifPresent(lot -> {
                lot.setLotEndsAt(Instant.now().plusSeconds(timerSeconds));
                auctionPlayerRepo.save(lot);
            });

        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        broadcast(auctionId, "TIMER_UPDATED", "Bid time per player set to " + timerSeconds + "s.", state);
        return state;
    }

    @Transactional
    public AuctionDtos.AuctionStateDto resetLotTimer(Long auctionId) {
        Auction auction = auctionRepo.findById(auctionId)
            .orElseThrow(() -> ApiException.notFound("Auction not found: " + auctionId));
        AuctionPlayer lot = auctionPlayerRepo.findByAuctionIdAndStatus(auctionId, Enums.LotStatus.LIVE)
            .orElseThrow(() -> ApiException.conflict("No live player currently on the block."));
        lot.setLotEndsAt(Instant.now().plusSeconds(Math.max(10, auction.getTimerSeconds())));
        auctionPlayerRepo.save(lot);

        AuctionDtos.AuctionStateDto state = buildStateDto(auction);
        broadcast(auctionId, "TIMER_RESET", "Timer reset to " + auction.getTimerSeconds() + "s for " + lot.getPlayer().getPlayerName(), state);
        return state;
    }

    @Transactional
    public void autoCloseExpiredLot(Long auctionId, Long lotId) {
        Auction auction = auctionRepo.findById(auctionId).orElse(null);
        if (auction == null || auction.getStatus() != Enums.AuctionStatus.LIVE) return;

        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(lotId).orElse(null);
        if (lot == null || lot.getStatus() != Enums.LotStatus.LIVE) return;
        if (lot.getLotEndsAt() == null || Instant.now().isBefore(lot.getLotEndsAt())) return;

        if (lot.getHighestTeam() != null && lot.getCurrentBid().compareTo(BigDecimal.ZERO) > 0) {
            declareSold(auctionId);
        } else {
            declareUnsold(auctionId);
        }
    }

    private AuctionDtos.AuctionStateDto buildStateDto(Auction auction) {
        List<AuctionPlayer> lots = auctionPlayerRepo.findByAuctionIdOrderByLotOrderAsc(auction.getId());
        int sold = (int) lots.stream().filter(l -> l.getStatus() == Enums.LotStatus.SOLD).count();
        int unsold = (int) lots.stream().filter(l -> l.getStatus() == Enums.LotStatus.UNSOLD).count();
        int queued = (int) lots.stream().filter(l -> l.getStatus() == Enums.LotStatus.QUEUED).count();

        AuctionPlayer current = lots.stream()
            .filter(l -> l.getStatus() == Enums.LotStatus.LIVE)
            .findFirst()
            .orElse(null);

        List<AuctionDtos.AuctionPlayerLotDto> lotDtos = lots.stream()
            .map(this::toLotDto)
            .toList();

        List<AuctionDtos.BidDto> recentBids = bidRepo.findTop25ByAuctionIdOrderByPlacedAtDesc(auction.getId()).stream()
            .map(b -> new AuctionDtos.BidDto(
                b.getId(), b.getAuction().getId(), b.getAuctionPlayer().getId(),
                b.getPlayer().getId(), b.getPlayer().getPlayerName(),
                b.getTeam().getId(), b.getTeam().getTeamName(), b.getTeam().getShortCode(),
                b.getAmount(), b.getPlacedAt()
            )).toList();

        List<AuctionDtos.AuctionResultDto> results = resultRepo.findByAuctionIdOrderByDecidedAtDesc(auction.getId()).stream()
            .map(this::toResultDto).toList();

        return new AuctionDtos.AuctionStateDto(
            auction.getId(),
            auction.getTitle(),
            auction.getSeason(),
            auction.getStatus(),
            auction.getBidIncrement(),
            auction.getTimerSeconds(),
            auction.isAiDraftModeEnabled(),
            auction.getStartedAt(),
            auction.getEndedAt(),
            lots.size(),
            sold,
            unsold,
            queued,
            current != null ? toLotDto(current) : null,
            lotDtos,
            recentBids,
            teamService.listTeams(),
            results
        );
    }

    private AuctionDtos.AuctionPlayerLotDto toLotDto(AuctionPlayer l) {
        return new AuctionDtos.AuctionPlayerLotDto(
            l.getId(),
            l.getAuction().getId(),
            l.getLotOrder(),
            l.getStatus(),
            l.getBasePrice(),
            l.getCurrentBid(),
            l.getHighestTeam() != null ? l.getHighestTeam().getId() : null,
            l.getHighestTeam() != null ? l.getHighestTeam().getTeamName() : null,
            l.getHighestTeam() != null ? l.getHighestTeam().getShortCode() : null,
            l.getLotEndsAt(),
            playerService.toSummaryDto(l.getPlayer())
        );
    }

    private AuctionDtos.AuctionResultDto toResultDto(AuctionResult r) {
        return new AuctionDtos.AuctionResultDto(
            r.getId(),
            r.getAuction().getId(),
            r.getAuction().getTitle(),
            r.getPlayer().getId(),
            r.getPlayer().getPlayerName(),
            r.getPlayer().getProfileImageUrl(),
            r.getPlayer().getPosition(),
            r.getWinningTeam() != null ? r.getWinningTeam().getId() : null,
            r.getWinningTeam() != null ? r.getWinningTeam().getTeamName() : null,
            r.getWinningTeam() != null ? r.getWinningTeam().getShortCode() : null,
            r.getFinalPrice(),
            r.getOutcome(),
            r.getDecisionMode(),
            r.getNotes(),
            r.getDecidedAt()
        );
    }

    private void broadcast(Long auctionId, String eventType, String message, Object payload) {
        try {
            AuctionDtos.AuctionEventMessage event = new AuctionDtos.AuctionEventMessage(
                eventType, auctionId, message, payload, Instant.now()
            );
            messagingTemplate.convertAndSend("/topic/auction/" + auctionId, event);
        } catch (Exception ignored) {
            // Do not fail DB transaction if WS broker is unavailable
        }
    }
}

