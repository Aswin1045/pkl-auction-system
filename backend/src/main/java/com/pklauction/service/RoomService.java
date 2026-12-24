package com.pklauction.service;

import com.pklauction.domain.*;
import com.pklauction.dto.AuctionDtos;
import com.pklauction.dto.RoomDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.repository.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class RoomService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long CHAT_COOLDOWN_MS = 1000L;

    private final GameRoomRepository roomRepo;
    private final RoomParticipantRepository participantRepo;
    private final RoomTeamStateRepository teamStateRepo;
    private final RoomSquadEntryRepository squadEntryRepo;
    private final RoomChatMessageRepository chatRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final com.pklauction.config.JwtService jwtService;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final TeamRepository teamRepo;
    private final PlayerRepository playerRepo;
    private final PlayerRatingRepository ratingRepo;
    private final AuctionRepository auctionRepo;
    private final AuctionPlayerRepository auctionPlayerRepo;
    private final BidRepository bidRepo;
    private final AuctionResultRepository resultRepo;
    private final PlayerService playerService;
    private final SimpMessagingTemplate messagingTemplate;
    private final com.pklauction.config.SquadRulesConfig squadRules;

    public RoomService(
        GameRoomRepository roomRepo,
        RoomParticipantRepository participantRepo,
        RoomTeamStateRepository teamStateRepo,
        RoomSquadEntryRepository squadEntryRepo,
        RoomChatMessageRepository chatRepo,
        UserRepository userRepo,
        RoleRepository roleRepo,
        com.pklauction.config.JwtService jwtService,
        org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
        TeamRepository teamRepo,
        PlayerRepository playerRepo,
        PlayerRatingRepository ratingRepo,
        AuctionRepository auctionRepo,
        AuctionPlayerRepository auctionPlayerRepo,
        BidRepository bidRepo,
        AuctionResultRepository resultRepo,
        PlayerService playerService,
        SimpMessagingTemplate messagingTemplate,
        com.pklauction.config.SquadRulesConfig squadRules
    ) {
        this.roomRepo = roomRepo;
        this.participantRepo = participantRepo;
        this.teamStateRepo = teamStateRepo;
        this.squadEntryRepo = squadEntryRepo;
        this.chatRepo = chatRepo;
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.ratingRepo = ratingRepo;
        this.auctionRepo = auctionRepo;
        this.auctionPlayerRepo = auctionPlayerRepo;
        this.bidRepo = bidRepo;
        this.resultRepo = resultRepo;
        this.playerService = playerService;
        this.messagingTemplate = messagingTemplate;
        this.squadRules = squadRules;
    }

    @Transactional(readOnly = true)
    public List<RoomDtos.RoomPreviewDto> listPublicRooms() {
        return roomRepo.findByPrivacyAndStatusInOrderByCreatedAtDesc(
                GameRoom.Privacy.PUBLIC,
                List.of(GameRoom.RoomStatus.LOBBY, GameRoom.RoomStatus.LIVE, GameRoom.RoomStatus.PAUSED)
            ).stream()
            .map(this::toPreviewDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<RoomDtos.RoomPreviewDto> listMyRooms(String email) {
        User user = getUser(email);
        return participantRepo.findByUserIdAndRemovedFalseOrderByJoinedAtDesc(user.getId()).stream()
            .map(RoomParticipant::getRoom)
            .map(this::toPreviewDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public RoomDtos.RoomPreviewDto previewRoom(String roomCode) {
        return toPreviewDto(getRoom(roomCode));
    }

    @Transactional(readOnly = true)
    public RoomDtos.RoomStateDto getRoomState(String roomCode) {
        return buildRoomState(getRoom(roomCode));
    }

    @Transactional
    public RoomDtos.AuthRoomSessionResponse createRoomWithOptionalGuest(RoomDtos.CreateRoomRequest req, String hostEmail) {
        User host;
        String issuedToken = null;
        if (hostEmail != null && !hostEmail.isBlank()) {
            host = getUser(hostEmail);
        } else {
            String displayName = req.hostDisplayName() != null && !req.hostDisplayName().isBlank()
                ? req.hostDisplayName().trim() : "Host";
            host = provisionGuestUser(displayName);
            issuedToken = jwtService.generateToken(host.getEmail(), host.getId(), List.of("ROLE_VIEWER"), null);
        }
        RoomDtos.RoomStateDto state = createRoom(req, host.getEmail());
        return new RoomDtos.AuthRoomSessionResponse(state, issuedToken, host.getId(), host.getFullName());
    }

    @Transactional
    public RoomDtos.AuthRoomSessionResponse joinRoomWithOptionalGuest(String roomCode, RoomDtos.JoinRoomRequest req, String existingEmail) {
        User user;
        String issuedToken = null;
        if (existingEmail != null && !existingEmail.isBlank()) {
            user = getUser(existingEmail);
        } else {
            String displayName = req != null && req.displayName() != null && !req.displayName().isBlank()
                ? req.displayName().trim() : "Player";
            user = provisionGuestUser(displayName);
            issuedToken = jwtService.generateToken(user.getEmail(), user.getId(), List.of("ROLE_VIEWER"), null);
        }
        RoomDtos.RoomStateDto state = joinRoom(roomCode, user.getEmail());
        if (req != null && req.teamId() != null && state.status() == GameRoom.RoomStatus.LOBBY) {
            state = selectTeam(roomCode, req.teamId(), user.getEmail());
        }
        return new RoomDtos.AuthRoomSessionResponse(state, issuedToken, user.getId(), user.getFullName());
    }

    private User provisionGuestUser(String rawName) {
        String name = rawName.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (name.length() > 40) name = name.substring(0, 40).trim();
        if (name.isBlank()) name = "Player";
        Role viewerRole = roleRepo.findByName("ROLE_VIEWER")
            .orElseGet(() -> roleRepo.save(new Role("ROLE_VIEWER")));
        User guest = new User();
        guest.setFullName(name);
        String uid = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        guest.setEmail("guest_" + uid + "@room.pkl.local");
        guest.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        guest.setRoles(Set.of(viewerRole));
        return userRepo.save(guest);
    }

    @Transactional
    public RoomDtos.RoomStateDto createRoom(RoomDtos.CreateRoomRequest req, String hostEmail) {
        User host = getUser(hostEmail);
        GameRoom.GameMode mode = req.gameMode();
        GameRoom.Privacy privacy = switch (mode) {
            case SINGLE_PLAYER -> GameRoom.Privacy.PRIVATE;
            case PUBLIC_MULTIPLAYER -> GameRoom.Privacy.PUBLIC;
            case PRIVATE_MULTIPLAYER -> req.privacy() != null ? req.privacy() : GameRoom.Privacy.PRIVATE;
        };

        // Official Season 12 baseline purse = ₹5,00,00,000 (500.00 Lakhs) per team across all 12 franchises
        BigDecimal defaultPurse = BigDecimal.valueOf(500.00);
        BigDecimal initialPurse = req.initialPurse() != null ? req.initialPurse() : defaultPurse;
        BigDecimal minInc = req.minBidIncrement() != null ? req.minBidIncrement() : BigDecimal.valueOf(10.00);
        String roomName = (req.roomName() != null && !req.roomName().isBlank())
            ? req.roomName().trim()
            : (host.getFullName() + "'s PKL Auction");

        int maxParticipants = mode == GameRoom.GameMode.SINGLE_PLAYER
            ? 1
            : (req.maxParticipants() != null ? req.maxParticipants() : 12);
        int numTeams = req.numTeams() != null ? req.numTeams() : 12;
        int timerSec = req.timerSeconds() != null ? req.timerSeconds() : 45;
        int maxSquad = req.maxSquadSize() != null ? req.maxSquadSize() : squadRules.getMaxSquadSize();
        int minSquad = Math.min(maxSquad, squadRules.getMinSquadSize());
        int minForeign = squadRules.getMinForeignPlayers();
        int maxForeign = squadRules.getMaxForeignPlayers();
        String poolType = normalizePool(req.playerPoolType());

        // Create dedicated Auction row for this room (reuses lot/bid/result tracking)
        Auction auction = new Auction();
        auction.setTitle(roomName);
        auction.setSeason(req.seasonPreset() != null && !req.seasonPreset().isBlank()
            ? req.seasonPreset() : "Season 12 Baseline (₹5 Cr)");
        auction.setStatus(Enums.AuctionStatus.DRAFT);
        auction.setBidIncrement(minInc);
        auction.setTimerSeconds(timerSec);
        auction.setAiDraftModeEnabled(false);
        auction = auctionRepo.save(auction);

        List<Player> pool = selectPlayerPool(poolType);
        int lotOrder = 1;
        for (Player p : pool) {
            AuctionPlayer lot = new AuctionPlayer();
            lot.setAuction(auction);
            lot.setPlayer(p);
            lot.setLotOrder(lotOrder++);
            lot.setBasePrice(p.getBasePrice());
            lot.setCurrentBid(BigDecimal.ZERO);
            lot.setStatus(Enums.LotStatus.QUEUED);
            auctionPlayerRepo.save(lot);
        }

        GameRoom room = new GameRoom();
        room.setRoomCode(generateUniqueCode());
        room.setRoomName(roomName);
        room.setGameMode(mode);
        room.setPrivacy(privacy);
        room.setStatus(GameRoom.RoomStatus.LOBBY);
        room.setHostUser(host);
        room.setAuction(auction);
        room.setMaxParticipants(maxParticipants);
        room.setNumTeams(numTeams);
        room.setInitialPurse(initialPurse);
        room.setAuctionType(req.auctionType() != null && !req.auctionType().isBlank()
            ? req.auctionType().trim().toUpperCase() : "STANDARD");
        room.setMinBidIncrement(minInc);
        room.setTimerSeconds(timerSec);
        room.setMaxSquadSize(maxSquad);
        room.setMinSquadSize(minSquad);
        room.setMinForeignPlayers(minForeign);
        room.setMaxForeignPlayers(maxForeign);
        room.setPlayerPoolType(poolType);
        room.setSharedTeamMode(Boolean.TRUE.equals(req.sharedTeamMode()));
        room.setAutoProgress(Boolean.TRUE.equals(req.autoProgress()));
        room.setChatEnabled(req.chatEnabled() == null || req.chatEnabled());
        room = roomRepo.save(room);

        // Initialize isolated per-room team purses (all 12 PKL teams by default with ₹5 Cr Season 12 baseline)
        List<Team> teams = teamRepo.findAll().stream()
            .sorted(Comparator.comparing(Team::getTeamName))
            .limit(numTeams)
            .toList();
        for (Team t : teams) {
            RoomTeamState rts = new RoomTeamState();
            rts.setRoom(room);
            rts.setTeam(t);
            rts.setInitialPurse(initialPurse);
            rts.setRemainingPurse(initialPurse);
            rts.setTotalSpending(BigDecimal.ZERO);
            teamStateRepo.save(rts);
        }

        // Auto-enroll creator as HOST participant & assign their chosen PKL team immediately
        RoomParticipant hp = new RoomParticipant();
        hp.setRoom(room);
        hp.setUser(host);
        hp.setDisplayName(req.hostDisplayName() != null && !req.hostDisplayName().isBlank()
            ? req.hostDisplayName().trim() : host.getFullName());
        hp.setHost(true);
        hp.setConnected(true);
        hp.setReady(true);
        Team chosenTeam = null;
        if (req.hostTeamId() != null) {
            chosenTeam = teams.stream()
                .filter(t -> t.getId().equals(req.hostTeamId()))
                .findFirst().orElse(null);
        }
        hp.setTeam(chosenTeam != null ? chosenTeam : (teams.isEmpty() ? null : teams.get(0)));
        participantRepo.save(hp);

        String teamLabel = hp.getTeam() != null ? " as " + hp.getTeam().getTeamName() : "";
        addSystemMessage(room, hp.getDisplayName() + " created room " + room.getRoomCode() + teamLabel + " (₹" + initialPurse.stripTrailingZeros().toPlainString() + "L purse per team).");
        return buildRoomState(room);
    }

    @Transactional
    public RoomDtos.RoomStateDto joinRoom(String roomCode, String email) {
        GameRoom room = getRoom(roomCode);
        User user = getUser(email);

        Optional<RoomParticipant> existingOpt = participantRepo.findByRoomIdAndUserId(room.getId(), user.getId());
        if (existingOpt.isPresent()) {
            RoomParticipant existing = existingOpt.get();
            if (existing.isRemoved()) {
                throw ApiException.forbidden("You were removed from this room by the host.");
            }
            // Rejoin/reconnect preserves team, purse, and purchased players
            existing.setConnected(true);
            existing.setLastSeenAt(Instant.now());
            participantRepo.save(existing);
            addSystemMessage(room, existing.getDisplayName() + " reconnected to the room.");
            RoomDtos.RoomStateDto state = buildRoomState(room);
            broadcastRoom(room.getRoomCode(), "PARTICIPANT_RECONNECTED", existing.getDisplayName() + " reconnected.", state);
            return state;
        }

        if (room.getStatus() != GameRoom.RoomStatus.LOBBY) {
            throw ApiException.conflict("Cannot join: this auction has already started (status: " + room.getStatus() + ").");
        }
        long currentCount = participantRepo.countByRoomIdAndRemovedFalse(room.getId());
        if (currentCount >= room.getMaxParticipants()) {
            throw ApiException.conflict("Cannot join: room is full (" + currentCount + "/" + room.getMaxParticipants() + ").");
        }

        RoomParticipant p = new RoomParticipant();
        p.setRoom(room);
        p.setUser(user);
        p.setDisplayName(user.getFullName());
        p.setHost(false);
        p.setConnected(true);
        p.setReady(false);
        participantRepo.save(p);

        addSystemMessage(room, user.getFullName() + " joined the room.");
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "PARTICIPANT_JOINED", user.getFullName() + " joined the room.", state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto reconnect(String roomCode, String email) {
        GameRoom room = getRoom(roomCode);
        User user = getUser(email);
        RoomParticipant p = participantRepo.findByRoomIdAndUserId(room.getId(), user.getId())
            .orElseThrow(() -> ApiException.forbidden("You are not a member of room " + room.getRoomCode()));
        if (p.isRemoved()) {
            throw ApiException.forbidden("You were removed from this room by the host.");
        }
        p.setConnected(true);
        p.setLastSeenAt(Instant.now());
        participantRepo.save(p);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "PARTICIPANT_RECONNECTED", p.getDisplayName() + " is online.", state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto leaveRoom(String roomCode, String email) {
        GameRoom room = getRoom(roomCode);
        User user = getUser(email);
        RoomParticipant p = participantRepo.findByRoomIdAndUserId(room.getId(), user.getId())
            .orElseThrow(() -> ApiException.notFound("Participant not found in room."));
        p.setConnected(false);
        p.setLastSeenAt(Instant.now());
        participantRepo.save(p);

        addSystemMessage(room, p.getDisplayName() + " disconnected (team & purse preserved).");
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "PARTICIPANT_DISCONNECTED", p.getDisplayName() + " left temporarily.", state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto selectTeam(String roomCode, Long teamId, String email) {
        GameRoom room = getRoom(roomCode);
        if (room.getStatus() != GameRoom.RoomStatus.LOBBY) {
            throw ApiException.conflict("Teams cannot be changed after the auction has started.");
        }
        User user = getUser(email);
        RoomParticipant p = requireActiveParticipant(room, user);

        RoomTeamState rts = teamStateRepo.findByRoomIdAndTeamId(room.getId(), teamId)
            .orElseThrow(() -> ApiException.badRequest("Selected team is not part of this room."));

        if (!room.isSharedTeamMode() &&
            participantRepo.existsByRoomIdAndTeamIdAndRemovedFalseAndUserIdNot(room.getId(), teamId, user.getId())) {
            throw ApiException.conflict(rts.getTeam().getTeamName() + " is already claimed by another participant.");
        }

        p.setTeam(rts.getTeam());
        p.setLastSeenAt(Instant.now());
        participantRepo.save(p);

        addSystemMessage(room, p.getDisplayName() + " selected " + rts.getTeam().getTeamName() + ".");
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "TEAM_SELECTED", p.getDisplayName() + " picked " + rts.getTeam().getTeamName(), state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto toggleReady(String roomCode, boolean ready, String email) {
        GameRoom room = getRoom(roomCode);
        if (room.getStatus() != GameRoom.RoomStatus.LOBBY) {
            throw ApiException.conflict("Ready status only applies in the lobby.");
        }
        User user = getUser(email);
        RoomParticipant p = requireActiveParticipant(room, user);
        if (ready && p.getTeam() == null) {
            throw ApiException.badRequest("Select a PKL team before marking yourself Ready.");
        }
        p.setReady(ready);
        p.setLastSeenAt(Instant.now());
        participantRepo.save(p);

        addSystemMessage(room, p.getDisplayName() + (ready ? " is READY." : " is not ready."));
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "READY_UPDATED", p.getDisplayName() + (ready ? " ready" : " not ready"), state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto kickParticipant(String roomCode, Long participantId, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);

        RoomParticipant target = participantRepo.findById(participantId)
            .orElseThrow(() -> ApiException.notFound("Participant not found."));
        if (!target.getRoom().getId().equals(room.getId())) {
            throw ApiException.badRequest("Participant does not belong to this room.");
        }
        if (target.isHost()) {
            throw ApiException.badRequest("Host cannot remove themselves.");
        }
        target.setRemoved(true);
        target.setConnected(false);
        participantRepo.save(target);

        addSystemMessage(room, target.getDisplayName() + " was removed by the host.");
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "PARTICIPANT_REMOVED", target.getDisplayName() + " was removed.", state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto startRoom(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() != GameRoom.RoomStatus.LOBBY) {
            throw ApiException.conflict("Room auction has already started (status: " + room.getStatus() + ").");
        }

        List<RoomParticipant> active = participantRepo.findByRoomIdAndRemovedFalseOrderByJoinedAtAsc(room.getId());
        if (room.getGameMode() != GameRoom.GameMode.SINGLE_PLAYER) {
            if (active.size() < 2) {
                throw ApiException.badRequest("At least 2 participants are required to start a multiplayer auction.");
            }
            for (RoomParticipant p : active) {
                if (p.getTeam() == null) {
                    throw ApiException.badRequest(p.getDisplayName() + " must select a team before starting.");
                }
                if (!p.isReady()) {
                    throw ApiException.badRequest("Waiting for " + p.getDisplayName() + " to mark Ready.");
                }
            }
        }

        room.setStatus(GameRoom.RoomStatus.LIVE);
        room.setUpdatedAt(Instant.now());
        roomRepo.save(room);

        Auction auction = room.getAuction();
        auction.setStatus(Enums.AuctionStatus.LIVE);
        auction.setStartedAt(Instant.now());
        auctionRepo.save(auction);

        AuctionPlayer first = introduceNextLot(room);
        String msg = first != null
            ? "Auction STARTED! First player on the block: " + first.getPlayer().getPlayerName()
            : "Auction started with no players queued.";
        addSystemMessage(room, msg);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "ROOM_STARTED", msg, state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto pauseRoom(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() != GameRoom.RoomStatus.LIVE) {
            throw ApiException.conflict("Only a LIVE auction can be paused.");
        }
        room.setStatus(GameRoom.RoomStatus.PAUSED);
        room.setUpdatedAt(Instant.now());
        roomRepo.save(room);
        room.getAuction().setStatus(Enums.AuctionStatus.PAUSED);
        auctionRepo.save(room.getAuction());

        addSystemMessage(room, "Auction PAUSED by host.");
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "ROOM_PAUSED", "Auction paused.", state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto resumeRoom(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() != GameRoom.RoomStatus.PAUSED) {
            throw ApiException.conflict("Only a PAUSED auction can be resumed.");
        }
        room.setStatus(GameRoom.RoomStatus.LIVE);
        room.setUpdatedAt(Instant.now());
        roomRepo.save(room);
        Auction auction = room.getAuction();
        auction.setStatus(Enums.AuctionStatus.LIVE);
        auctionRepo.save(auction);

        auctionPlayerRepo.findByAuctionIdAndStatus(auction.getId(), Enums.LotStatus.LIVE)
            .ifPresent(lot -> {
                lot.setLotEndsAt(Instant.now().plusSeconds(room.getTimerSeconds()));
                auctionPlayerRepo.save(lot);
            });

        addSystemMessage(room, "Auction RESUMED by host.");
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "ROOM_RESUMED", "Auction resumed!", state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto skipCurrentPlayer(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() != GameRoom.RoomStatus.LIVE && room.getStatus() != GameRoom.RoomStatus.PAUSED) {
            throw ApiException.conflict("Auction is not active.");
        }
        Auction auction = room.getAuction();
        AuctionPlayer current = auctionPlayerRepo.findByAuctionIdAndStatus(auction.getId(), Enums.LotStatus.LIVE)
            .orElseThrow(() -> ApiException.conflict("No active player to skip."));

        if (current.getHighestTeam() != null) {
            throw ApiException.conflict("Cannot skip a player who already has valid bids. Use Declare SOLD or UNSOLD.");
        }

        // Move lot to the end of queue
        int maxOrder = auctionPlayerRepo.findByAuctionIdOrderByLotOrderAsc(auction.getId()).stream()
            .mapToInt(AuctionPlayer::getLotOrder).max().orElse(0);
        current.setStatus(Enums.LotStatus.QUEUED);
        current.setLotOrder(maxOrder + 1);
        current.setLotEndsAt(null);
        auctionPlayerRepo.save(current);

        String skippedName = current.getPlayer().getPlayerName();
        AuctionPlayer next = introduceNextLot(room);
        String msg = next != null
            ? "Skipped " + skippedName + ". Next on the block: " + next.getPlayer().getPlayerName()
            : "Skipped " + skippedName + ".";
        addSystemMessage(room, msg);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "PLAYER_SKIPPED", msg, state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto nextPlayer(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() == GameRoom.RoomStatus.COMPLETED) {
            throw ApiException.conflict("Auction is already completed.");
        }
        if (auctionPlayerRepo.findByAuctionIdAndStatus(room.getAuction().getId(), Enums.LotStatus.LIVE).isPresent()) {
            throw ApiException.conflict("Close the current live lot (Sold or Unsold) before advancing.");
        }
        AuctionPlayer next = introduceNextLot(room);
        String msg = next != null
            ? "Now on the block: " + next.getPlayer().getPlayerName()
            : "All players completed! Auction ended.";
        addSystemMessage(room, msg);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), next != null ? "PLAYER_INTRODUCED" : "ROOM_COMPLETED", msg, state);
        return state;
    }

    /**
     * Server-authoritative room bidding with pessimistic locks on BOTH AuctionPlayer and RoomTeamState.
     * In multiplayer modes, participants may only bid for their assigned team.
     */
    @Transactional
    public RoomDtos.RoomStateDto placeBid(String roomCode, RoomDtos.RoomBidRequest req, String email) {
        GameRoom room = getRoom(roomCode);
        if (room.getStatus() != GameRoom.RoomStatus.LIVE) {
            throw ApiException.conflict("Bidding rejected: room is not LIVE (status: " + room.getStatus() + ").");
        }
        User user = getUser(email);
        RoomParticipant participant = requireActiveParticipant(room, user);
        participant.setConnected(true);
        participant.setLastSeenAt(Instant.now());
        participantRepo.save(participant);

        // Enforce strict team ownership in multiplayer modes
        if (room.getGameMode() != GameRoom.GameMode.SINGLE_PLAYER) {
            if (participant.getTeam() == null) {
                throw ApiException.forbidden("You do not control a team in this room.");
            }
            if (!participant.getTeam().getId().equals(req.teamId())) {
                throw ApiException.forbidden("You can only place bids for your assigned team: " + participant.getTeam().getTeamName());
            }
        }

        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(req.auctionPlayerId())
            .orElseThrow(() -> ApiException.notFound("Auction lot not found."));
        if (!lot.getAuction().getId().equals(room.getAuction().getId())) {
            throw ApiException.badRequest("Lot does not belong to this room.");
        }
        if (lot.getStatus() != Enums.LotStatus.LIVE) {
            throw ApiException.conflict("Bidding closed for " + lot.getPlayer().getPlayerName() + ".");
        }
        if (lot.getLotEndsAt() != null && Instant.now().isAfter(lot.getLotEndsAt())) {
            throw ApiException.conflict("Bidding time has expired for " + lot.getPlayer().getPlayerName() + ".");
        }
        if (squadEntryRepo.existsByRoomIdAndPlayerId(room.getId(), lot.getPlayer().getId())) {
            throw ApiException.conflict("Player has already been sold in this room.");
        }

        RoomTeamState rts = teamStateRepo.findForUpdate(room.getId(), req.teamId())
            .orElseThrow(() -> ApiException.notFound("Team not participating in this room."));
        squadRules.validateBidOrPurchase(
            rts.getTeam().getTeamName(),
            rts.getSquadSize(),
            rts.getForeignPlayersCount(),
            lot.getPlayer(),
            room.getMaxSquadSize(),
            room.getMaxForeignPlayers()
        );

        BigDecimal minRequired = lot.getHighestTeam() == null
            ? lot.getBasePrice()
            : lot.getCurrentBid().add(room.getMinBidIncrement());

        if (req.amount().compareTo(minRequired) < 0) {
            throw ApiException.badRequest("Invalid bid: minimum valid bid is ₹" + minRequired + "L.");
        }
        if (req.amount().compareTo(rts.getRemainingPurse()) > 0) {
            throw ApiException.badRequest("Insufficient purse: " + rts.getTeam().getTeamName() + " has ₹" + rts.getRemainingPurse() + "L left.");
        }
        if (lot.getHighestTeam() != null && lot.getHighestTeam().getId().equals(rts.getTeam().getId())) {
            throw ApiException.badRequest(rts.getTeam().getTeamName() + " already holds the highest valid bid.");
        }

        Bid bid = new Bid();
        bid.setAuction(room.getAuction());
        bid.setAuctionPlayer(lot);
        bid.setPlayer(lot.getPlayer());
        bid.setTeam(rts.getTeam());
        bid.setPlacedByUser(user);
        bid.setAmount(req.amount());
        bid.setValid(true);
        bid.setPlacedAt(Instant.now());
        bidRepo.save(bid);

        lot.setCurrentBid(req.amount());
        lot.setHighestTeam(rts.getTeam());
        lot.setLotEndsAt(Instant.now().plusSeconds(Math.max(10, room.getTimerSeconds())));
        auctionPlayerRepo.save(lot);

        String msg = user.getFullName() + " (" + rts.getTeam().getTeamName() + ") bid ₹" + req.amount() + "L for " + lot.getPlayer().getPlayerName();
        addSystemMessage(room, msg);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "BID_PLACED", msg, state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto updateTimer(String roomCode, int timerSeconds, String hostEmail) {
        if (timerSeconds < 10 || timerSeconds > 300) {
            throw ApiException.badRequest("Bid time per player must be between 10 and 300 seconds.");
        }
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        room.setTimerSeconds(timerSeconds);
        room.setUpdatedAt(Instant.now());
        roomRepo.save(room);

        Auction auction = room.getAuction();
        auction.setTimerSeconds(timerSeconds);
        auctionRepo.save(auction);

        if (room.getStatus() == GameRoom.RoomStatus.LIVE) {
            auctionPlayerRepo.findByAuctionIdAndStatus(auction.getId(), Enums.LotStatus.LIVE)
                .ifPresent(lot -> {
                    lot.setLotEndsAt(Instant.now().plusSeconds(timerSeconds));
                    auctionPlayerRepo.save(lot);
                });
        }

        String msg = "Bid time per player set to " + timerSeconds + "s by host.";
        addSystemMessage(room, msg);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "TIMER_UPDATED", msg, state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto resetLotTimer(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() != GameRoom.RoomStatus.LIVE) {
            throw ApiException.conflict("Room auction must be LIVE to reset the timer.");
        }
        AuctionPlayer lot = auctionPlayerRepo.findByAuctionIdAndStatus(room.getAuction().getId(), Enums.LotStatus.LIVE)
            .orElseThrow(() -> ApiException.conflict("No live player currently on the block."));
        lot.setLotEndsAt(Instant.now().plusSeconds(Math.max(10, room.getTimerSeconds())));
        auctionPlayerRepo.save(lot);

        String msg = "Timer reset to " + room.getTimerSeconds() + "s for " + lot.getPlayer().getPlayerName() + ".";
        addSystemMessage(room, msg);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "TIMER_RESET", msg, state);
        return state;
    }

    @Transactional
    public void autoCloseExpiredLot(String roomCode, Long lotId) {
        GameRoom room = roomRepo.findByRoomCodeIgnoreCase(roomCode).orElse(null);
        if (room == null || room.getStatus() != GameRoom.RoomStatus.LIVE) return;

        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(lotId).orElse(null);
        if (lot == null || lot.getStatus() != Enums.LotStatus.LIVE) return;
        if (lot.getLotEndsAt() == null || Instant.now().isBefore(lot.getLotEndsAt())) return;

        String hostEmail = room.getHostUser().getEmail();
        addSystemMessage(room, "Time's up for " + lot.getPlayer().getPlayerName() + "!");
        if (lot.getHighestTeam() != null && lot.getCurrentBid().compareTo(BigDecimal.ZERO) > 0) {
            declareSold(room.getRoomCode(), hostEmail);
        } else {
            declareUnsold(room.getRoomCode(), hostEmail);
        }
    }

    @Transactional
    public RoomDtos.RoomStateDto declareSold(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() == GameRoom.RoomStatus.COMPLETED) {
            throw ApiException.conflict("Auction is closed; results cannot be changed.");
        }
        Auction auction = room.getAuction();
        AuctionPlayer liveRef = auctionPlayerRepo.findByAuctionIdAndStatus(auction.getId(), Enums.LotStatus.LIVE)
            .orElseThrow(() -> ApiException.conflict("No live player currently on the block."));
        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(liveRef.getId())
            .orElseThrow(() -> ApiException.notFound("Lot not found."));

        if (lot.getHighestTeam() == null || lot.getCurrentBid().compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("No valid bids placed. Use Declare UNSOLD instead.");
        }
        if (squadEntryRepo.existsByRoomIdAndPlayerId(room.getId(), lot.getPlayer().getId())) {
            throw ApiException.conflict("Duplicate purchase blocked.");
        }

        RoomTeamState winnerState = teamStateRepo.findForUpdate(room.getId(), lot.getHighestTeam().getId())
            .orElseThrow(() -> ApiException.notFound("Winning team state not found."));
        BigDecimal finalPrice = lot.getCurrentBid();
        if (finalPrice.compareTo(winnerState.getRemainingPurse()) > 0) {
            throw ApiException.conflict("Winning team purse no longer covers the final bid.");
        }

        // Enforce uniform PKL squad rules under lock before confirming purchase
        Player p = lot.getPlayer();
        squadRules.validateBidOrPurchase(
            winnerState.getTeam().getTeamName(),
            winnerState.getSquadSize(),
            winnerState.getForeignPlayersCount(),
            p,
            room.getMaxSquadSize(),
            room.getMaxForeignPlayers()
        );

        // Deduct purse & update isolated room squad stats (incl. foreign/Indian split)
        winnerState.setRemainingPurse(winnerState.getRemainingPurse().subtract(finalPrice));
        winnerState.setTotalSpending(winnerState.getTotalSpending().add(finalPrice));
        winnerState.setSquadSize(winnerState.getSquadSize() + 1);
        if (com.pklauction.config.SquadRulesConfig.isForeignPlayer(p)) {
            winnerState.setForeignPlayersCount(winnerState.getForeignPlayersCount() + 1);
        } else {
            winnerState.setIndianPlayersCount(winnerState.getIndianPlayersCount() + 1);
        }
        switch (p.getPosition()) {
            case RAIDER -> winnerState.setRaidersCount(winnerState.getRaidersCount() + 1);
            case DEFENDER -> winnerState.setDefendersCount(winnerState.getDefendersCount() + 1);
            case ALL_ROUNDER -> winnerState.setAllRoundersCount(winnerState.getAllRoundersCount() + 1);
        }
        BigDecimal playerRating = ratingRepo.findByPlayerId(p.getId())
            .map(PlayerRating::getOverallRating).orElse(BigDecimal.ZERO);
        winnerState.setTotalRatingSum(winnerState.getTotalRatingSum().add(playerRating));
        teamStateRepo.save(winnerState);

        RoomSquadEntry entry = new RoomSquadEntry();
        entry.setRoom(room);
        entry.setTeam(winnerState.getTeam());
        entry.setPlayer(p);
        entry.setPurchasePrice(finalPrice);
        squadEntryRepo.save(entry);

        lot.setStatus(Enums.LotStatus.SOLD);
        lot.setLotEndsAt(null);
        auctionPlayerRepo.save(lot);

        AuctionResult result = new AuctionResult();
        result.setAuction(auction);
        result.setAuctionPlayer(lot);
        result.setPlayer(p);
        result.setWinningTeam(winnerState.getTeam());
        result.setFinalPrice(finalPrice);
        result.setOutcome(Enums.AuctionOutcome.SOLD);
        result.setDecisionMode(Enums.DecisionMode.REAL_AUCTION);
        result.setNotes("Sold to highest valid bidder in room " + room.getRoomCode());
        resultRepo.save(result);

        auction.setCurrentAuctionPlayerId(null);
        auctionRepo.save(auction);

        String msg = "SOLD! " + p.getPlayerName() + " → " + winnerState.getTeam().getTeamName() + " for ₹" + finalPrice + "L";
        addSystemMessage(room, msg);

        if (room.isAutoProgress()) {
            introduceNextLot(room);
        }
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "PLAYER_SOLD", msg, state);
        return state;
    }

    @Transactional
    public RoomDtos.RoomStateDto declareUnsold(String roomCode, String hostEmail) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() == GameRoom.RoomStatus.COMPLETED) {
            throw ApiException.conflict("Auction is closed; results cannot be changed.");
        }
        Auction auction = room.getAuction();
        AuctionPlayer liveRef = auctionPlayerRepo.findByAuctionIdAndStatus(auction.getId(), Enums.LotStatus.LIVE)
            .orElseThrow(() -> ApiException.conflict("No live player currently on the block."));
        AuctionPlayer lot = auctionPlayerRepo.findByIdForUpdate(liveRef.getId())
            .orElseThrow(() -> ApiException.notFound("Lot not found."));

        lot.setStatus(Enums.LotStatus.UNSOLD);
        lot.setLotEndsAt(null);
        auctionPlayerRepo.save(lot);

        AuctionResult result = new AuctionResult();
        result.setAuction(auction);
        result.setAuctionPlayer(lot);
        result.setPlayer(lot.getPlayer());
        result.setWinningTeam(null);
        result.setFinalPrice(BigDecimal.ZERO);
        result.setOutcome(Enums.AuctionOutcome.UNSOLD);
        result.setDecisionMode(Enums.DecisionMode.REAL_AUCTION);
        result.setNotes("Closed unsold in room " + room.getRoomCode());
        resultRepo.save(result);

        auction.setCurrentAuctionPlayerId(null);
        auctionRepo.save(auction);

        String msg = "UNSOLD: " + lot.getPlayer().getPlayerName();
        addSystemMessage(room, msg);

        if (room.isAutoProgress()) {
            introduceNextLot(room);
        }
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "PLAYER_UNSOLD", msg, state);
        return state;
    }

    @Transactional(readOnly = true)
    public List<com.pklauction.config.SquadRulesConfig.SquadValidationResult> getSquadValidationReport(String roomCode) {
        GameRoom room = getRoom(roomCode);
        return teamStateRepo.findByRoomIdOrderByTeamTeamNameAsc(room.getId()).stream()
            .map(rts -> squadRules.evaluateTeam(
                rts.getTeam().getTeamName(),
                rts.getSquadSize(),
                rts.getForeignPlayersCount(),
                room.getMinSquadSize(),
                room.getMaxSquadSize(),
                room.getMinForeignPlayers(),
                room.getMaxForeignPlayers()
            )).toList();
    }

    @Transactional
    public RoomDtos.RoomStateDto endRoom(String roomCode, String hostEmail) {
        return endRoom(roomCode, hostEmail, false);
    }

    @Transactional
    public RoomDtos.RoomStateDto endRoom(String roomCode, String hostEmail, boolean forceClose) {
        GameRoom room = getRoom(roomCode);
        requireHost(room, hostEmail);
        if (room.getStatus() == GameRoom.RoomStatus.COMPLETED) {
            throw ApiException.conflict("Room auction is already completed.");
        }

        List<com.pklauction.config.SquadRulesConfig.SquadValidationResult> validation = getSquadValidationReport(roomCode);
        List<com.pklauction.config.SquadRulesConfig.SquadValidationResult> invalidTeams = validation.stream()
            .filter(v -> !v.valid()).toList();
        if (!forceClose && !invalidTeams.isEmpty()) {
            String summary = invalidTeams.stream()
                .limit(4)
                .map(v -> v.teamName() + " [" + String.join("; ", v.missingRequirements()) + "]")
                .reduce((a, b) -> a + " | " + b).orElse("");
            throw ApiException.conflict(
                "Cannot complete auction — " + invalidTeams.size() + " team(s) violate squad rules (" +
                room.getMinSquadSize() + "-" + room.getMaxSquadSize() + " players, " +
                room.getMinForeignPlayers() + "-" + room.getMaxForeignPlayers() + " foreign): " + summary
            );
        }

        room.setStatus(GameRoom.RoomStatus.COMPLETED);
        room.setUpdatedAt(Instant.now());
        roomRepo.save(room);
        Auction auction = room.getAuction();
        auction.setStatus(Enums.AuctionStatus.COMPLETED);
        auction.setEndedAt(Instant.now());
        auctionRepo.save(auction);

        String note = invalidTeams.isEmpty()
            ? "Auction COMPLETED! All 12 teams passed PKL squad validation."
            : "Auction ENDED early (" + invalidTeams.size() + " team(s) flagged incomplete in validation report).";
        addSystemMessage(room, note);
        RoomDtos.RoomStateDto state = buildRoomState(room);
        broadcastRoom(room.getRoomCode(), "ROOM_COMPLETED", note, state);
        return state;
    }

    @Transactional
    public RoomDtos.ChatMessageDto sendChat(String roomCode, String content, String email) {
        GameRoom room = getRoom(roomCode);
        if (!room.isChatEnabled()) {
            throw ApiException.badRequest("Chat is disabled in this room.");
        }
        User user = getUser(email);
        requireActiveParticipant(room, user);

        String cleaned = content.trim();
        if (cleaned.isEmpty()) {
            throw ApiException.badRequest("Message cannot be empty.");
        }
        if (cleaned.length() > 300) {
            throw ApiException.badRequest("Message must be 300 characters or fewer.");
        }

        // Anti-spam cooldown (1 message per second per user)
        chatRepo.findFirstByRoomIdAndSenderUserIdAndMessageTypeOrderByCreatedAtDesc(
                room.getId(), user.getId(), RoomChatMessage.MessageType.CHAT)
            .ifPresent(last -> {
                long ms = Duration.between(last.getCreatedAt(), Instant.now()).toMillis();
                if (ms < CHAT_COOLDOWN_MS) {
                    throw ApiException.badRequest("Please wait a moment before sending another message.");
                }
            });

        RoomChatMessage msg = new RoomChatMessage();
        msg.setRoom(room);
        msg.setSenderUser(user);
        msg.setSenderName(user.getFullName());
        msg.setMessageType(RoomChatMessage.MessageType.CHAT);
        msg.setContent(cleaned);
        msg.setCreatedAt(Instant.now());
        msg = chatRepo.save(msg);

        RoomDtos.ChatMessageDto dto = toChatDto(msg);
        try {
            messagingTemplate.convertAndSend("/topic/room/" + room.getRoomCode() + "/chat", dto);
        } catch (Exception ignored) {}
        return dto;
    }

    private AuctionPlayer introduceNextLot(GameRoom room) {
        Auction auction = room.getAuction();
        AuctionPlayer next = auctionPlayerRepo
            .findFirstByAuctionIdAndStatusOrderByLotOrderAsc(auction.getId(), Enums.LotStatus.QUEUED)
            .orElse(null);

        if (next == null) {
            room.setStatus(GameRoom.RoomStatus.COMPLETED);
            room.setUpdatedAt(Instant.now());
            roomRepo.save(room);
            auction.setStatus(Enums.AuctionStatus.COMPLETED);
            auction.setEndedAt(Instant.now());
            auction.setCurrentAuctionPlayerId(null);
            auctionRepo.save(auction);
            return null;
        }

        next.setStatus(Enums.LotStatus.LIVE);
        next.setCurrentBid(BigDecimal.ZERO);
        next.setHighestTeam(null);
        next.setLotEndsAt(Instant.now().plusSeconds(room.getTimerSeconds()));
        next = auctionPlayerRepo.save(next);
        auction.setCurrentAuctionPlayerId(next.getId());
        auctionRepo.save(auction);
        return next;
    }

    private RoomDtos.RoomPreviewDto toPreviewDto(GameRoom r) {
        List<RoomParticipant> active = participantRepo.findByRoomIdAndRemovedFalseOrderByJoinedAtAsc(r.getId());
        List<String> takenTeams = active.stream()
            .filter(p -> p.getTeam() != null)
            .map(p -> p.getTeam().getTeamName())
            .distinct()
            .toList();
        return new RoomDtos.RoomPreviewDto(
            r.getRoomCode(),
            r.getRoomName(),
            r.getHostUser().getFullName(),
            r.getGameMode(),
            r.getPrivacy(),
            r.getStatus(),
            active.size(),
            r.getMaxParticipants(),
            Math.max(0, r.getMaxParticipants() - active.size()),
            r.getNumTeams(),
            r.getInitialPurse(),
            r.getMinBidIncrement(),
            r.getTimerSeconds(),
            r.getPlayerPoolType(),
            r.isSharedTeamMode(),
            takenTeams,
            r.getCreatedAt()
        );
    }

    private RoomDtos.RoomStateDto buildRoomState(GameRoom room) {
        Auction auction = room.getAuction();
        List<AuctionPlayer> lots = auctionPlayerRepo.findByAuctionIdOrderByLotOrderAsc(auction.getId());
        int sold = (int) lots.stream().filter(l -> l.getStatus() == Enums.LotStatus.SOLD).count();
        int unsold = (int) lots.stream().filter(l -> l.getStatus() == Enums.LotStatus.UNSOLD).count();
        int queued = (int) lots.stream().filter(l -> l.getStatus() == Enums.LotStatus.QUEUED).count();

        AuctionPlayer current = lots.stream()
            .filter(l -> l.getStatus() == Enums.LotStatus.LIVE)
            .findFirst().orElse(null);

        List<RoomParticipant> participants = participantRepo.findByRoomIdAndRemovedFalseOrderByJoinedAtAsc(room.getId());
        Map<Long, RoomParticipant> controllerByTeam = new HashMap<>();
        for (RoomParticipant p : participants) {
            if (p.getTeam() != null) {
                controllerByTeam.putIfAbsent(p.getTeam().getId(), p);
            }
        }

        List<RoomDtos.ParticipantDto> pDtos = participants.stream()
            .map(p -> new RoomDtos.ParticipantDto(
                p.getId(),
                p.getUser().getId(),
                p.getDisplayName(),
                p.getTeam() != null ? p.getTeam().getId() : null,
                p.getTeam() != null ? p.getTeam().getTeamName() : null,
                p.getTeam() != null ? p.getTeam().getShortCode() : null,
                p.getTeam() != null ? p.getTeam().getPrimaryColor() : null,
                p.isReady(),
                p.isConnected(),
                p.isHost(),
                p.getJoinedAt(),
                p.getLastSeenAt()
            )).toList();

        List<RoomDtos.RoomTeamDto> teamDtos = teamStateRepo.findByRoomIdOrderByTeamTeamNameAsc(room.getId()).stream()
            .map(rts -> {
                List<RoomDtos.RoomSquadPlayerDto> squad = squadEntryRepo
                    .findByRoomIdAndTeamIdOrderByPurchasePriceDesc(room.getId(), rts.getTeam().getId()).stream()
                    .map(e -> {
                        BigDecimal rating = ratingRepo.findByPlayerId(e.getPlayer().getId())
                            .map(PlayerRating::getOverallRating).orElse(BigDecimal.ZERO);
                        return new RoomDtos.RoomSquadPlayerDto(
                            e.getPlayer().getId(),
                            e.getPlayer().getPlayerName(),
                            e.getPlayer().getProfileImageUrl(),
                            e.getPlayer().getPosition(),
                            e.getPurchasePrice(),
                            rating,
                            e.getAcquiredByUser() != null ? e.getAcquiredByUser().getFullName() : null
                        );
                    }).toList();
                BigDecimal avgRating = rts.getSquadSize() == 0
                    ? BigDecimal.ZERO
                    : rts.getTotalRatingSum().divide(BigDecimal.valueOf(rts.getSquadSize()), 2, RoundingMode.HALF_UP);
                RoomParticipant ctrl = controllerByTeam.get(rts.getTeam().getId());
                com.pklauction.config.SquadRulesConfig.SquadValidationResult vr = squadRules.evaluateTeam(
                    rts.getTeam().getTeamName(),
                    rts.getSquadSize(),
                    rts.getForeignPlayersCount(),
                    room.getMinSquadSize(),
                    room.getMaxSquadSize(),
                    room.getMinForeignPlayers(),
                    room.getMaxForeignPlayers()
                );
                return new RoomDtos.RoomTeamDto(
                    rts.getTeam().getId(),
                    rts.getTeam().getTeamName(),
                    rts.getTeam().getShortCode(),
                    rts.getTeam().getPrimaryColor(),
                    rts.getTeam().getAccentColor(),
                    rts.getInitialPurse(),
                    rts.getRemainingPurse(),
                    rts.getTotalSpending(),
                    rts.getSquadSize(),
                    vr.minSquadSize(),
                    vr.maxSquadSize(),
                    vr.remainingSlots(),
                    vr.foreignPlayers(),
                    vr.indianPlayers(),
                    vr.minForeignPlayers(),
                    vr.maxForeignPlayers(),
                    vr.valid(),
                    vr.missingRequirements(),
                    rts.getRaidersCount(),
                    rts.getDefendersCount(),
                    rts.getAllRoundersCount(),
                    avgRating,
                    ctrl != null ? ctrl.getDisplayName() : null,
                    ctrl != null ? ctrl.getUser().getId() : null,
                    squad
                );
            }).toList();

        List<AuctionDtos.BidDto> recentBids = bidRepo.findTop25ByAuctionIdOrderByPlacedAtDesc(auction.getId()).stream()
            .map(b -> new AuctionDtos.BidDto(
                b.getId(), auction.getId(), b.getAuctionPlayer().getId(),
                b.getPlayer().getId(), b.getPlayer().getPlayerName(),
                b.getTeam().getId(), b.getTeam().getTeamName(), b.getTeam().getShortCode(),
                b.getAmount(), b.getPlacedAt()
            )).toList();

        List<AuctionDtos.AuctionResultDto> results = resultRepo.findByAuctionIdOrderByDecidedAtDesc(auction.getId()).stream()
            .map(r -> new AuctionDtos.AuctionResultDto(
                r.getId(), auction.getId(), auction.getTitle(),
                r.getPlayer().getId(), r.getPlayer().getPlayerName(), r.getPlayer().getProfileImageUrl(),
                r.getPlayer().getPosition(),
                r.getWinningTeam() != null ? r.getWinningTeam().getId() : null,
                r.getWinningTeam() != null ? r.getWinningTeam().getTeamName() : null,
                r.getWinningTeam() != null ? r.getWinningTeam().getShortCode() : null,
                r.getFinalPrice(), r.getOutcome(), r.getDecisionMode(), r.getNotes(), r.getDecidedAt()
            )).toList();

        List<RoomDtos.ChatMessageDto> chats = new ArrayList<>(
            chatRepo.findTop60ByRoomIdOrderByCreatedAtDesc(room.getId()).stream()
                .map(this::toChatDto).toList()
        );
        Collections.reverse(chats);

        AuctionDtos.AuctionPlayerLotDto currentLotDto = current == null ? null : new AuctionDtos.AuctionPlayerLotDto(
            current.getId(), auction.getId(), current.getLotOrder(), current.getStatus(),
            current.getBasePrice(), current.getCurrentBid(),
            current.getHighestTeam() != null ? current.getHighestTeam().getId() : null,
            current.getHighestTeam() != null ? current.getHighestTeam().getTeamName() : null,
            current.getHighestTeam() != null ? current.getHighestTeam().getShortCode() : null,
            current.getLotEndsAt(),
            playerService.toSummaryDto(current.getPlayer())
        );

        return new RoomDtos.RoomStateDto(
            room.getId(),
            room.getRoomCode(),
            room.getRoomName(),
            "/rooms/" + room.getRoomCode(),
            room.getGameMode(),
            room.getPrivacy(),
            room.getStatus(),
            room.getHostUser().getId(),
            room.getHostUser().getFullName(),
            auction.getId(),
            room.getMaxParticipants(),
            room.getNumTeams(),
            room.getInitialPurse(),
            room.getAuctionType(),
            room.getMinBidIncrement(),
            room.getTimerSeconds(),
            room.getMinSquadSize(),
            room.getMaxSquadSize(),
            room.getMinForeignPlayers(),
            room.getMaxForeignPlayers(),
            room.getPlayerPoolType(),
            room.isSharedTeamMode(),
            room.isAutoProgress(),
            room.isChatEnabled(),
            lots.size(), sold, unsold, queued,
            currentLotDto,
            pDtos,
            teamDtos,
            recentBids,
            results,
            chats,
            room.getCreatedAt(),
            room.getUpdatedAt()
        );
    }

    private void addSystemMessage(GameRoom room, String content) {
        RoomChatMessage msg = new RoomChatMessage();
        msg.setRoom(room);
        msg.setSenderName("SYSTEM");
        msg.setMessageType(RoomChatMessage.MessageType.SYSTEM);
        msg.setContent(content.length() > 395 ? content.substring(0, 395) : content);
        msg.setCreatedAt(Instant.now());
        msg = chatRepo.save(msg);
        try {
            messagingTemplate.convertAndSend("/topic/room/" + room.getRoomCode() + "/chat", toChatDto(msg));
        } catch (Exception ignored) {}
    }

    private void broadcastRoom(String roomCode, String eventType, String message, Object payload) {
        try {
            RoomDtos.RoomEventMessage evt = new RoomDtos.RoomEventMessage(
                eventType, roomCode, message, payload, Instant.now()
            );
            messagingTemplate.convertAndSend("/topic/room/" + roomCode, evt);
        } catch (Exception ignored) {}
    }

    private RoomDtos.ChatMessageDto toChatDto(RoomChatMessage m) {
        return new RoomDtos.ChatMessageDto(
            m.getId(),
            m.getSenderUser() != null ? m.getSenderUser().getId() : null,
            m.getSenderName(),
            m.getMessageType(),
            m.getContent(),
            m.getCreatedAt()
        );
    }

    private List<Player> selectPlayerPool(String poolType) {
        List<Player> all = playerRepo.findAll().stream()
            .sorted(Comparator.comparing(Player::getId))
            .toList();
        return switch (poolType) {
            case "ELITE" -> all.stream()
                .filter(p -> ratingRepo.findByPlayerId(p.getId())
                    .map(r -> r.getOverallRating().doubleValue() >= 80.0).orElse(false))
                .toList();
            case "RAIDERS" -> all.stream().filter(p -> p.getPosition() == Enums.Position.RAIDER).toList();
            case "DEFENDERS" -> all.stream().filter(p -> p.getPosition() == Enums.Position.DEFENDER).toList();
            case "ALL_ROUNDERS" -> all.stream().filter(p -> p.getPosition() == Enums.Position.ALL_ROUNDER).toList();
            default -> all;
        };
    }

    private String normalizePool(String raw) {
        if (raw == null || raw.isBlank()) return "ALL";
        String up = raw.trim().toUpperCase(Locale.ROOT);
        return switch (up) {
            case "ELITE", "RAIDERS", "DEFENDERS", "ALL_ROUNDERS" -> up;
            default -> "ALL";
        };
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 25; attempt++) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            if (!roomRepo.existsByRoomCodeIgnoreCase(code)) return code;
        }
        throw new IllegalStateException("Failed to generate unique room code");
    }

    private GameRoom getRoom(String roomCode) {
        return roomRepo.findByRoomCodeIgnoreCase(roomCode.trim())
            .orElseThrow(() -> ApiException.notFound("Room not found: " + roomCode));
    }

    private User getUser(String email) {
        return userRepo.findByEmailIgnoreCase(email)
            .orElseThrow(() -> ApiException.notFound("User account not found."));
    }

    private RoomParticipant requireActiveParticipant(GameRoom room, User user) {
        RoomParticipant p = participantRepo.findByRoomIdAndUserId(room.getId(), user.getId())
            .orElseThrow(() -> ApiException.forbidden("Join room " + room.getRoomCode() + " first."));
        if (p.isRemoved()) {
            throw ApiException.forbidden("You were removed from this room by the host.");
        }
        return p;
    }

    private void requireHost(GameRoom room, String email) {
        if (!room.getHostUser().getEmail().equalsIgnoreCase(email)) {
            throw ApiException.forbidden("Only the room host can perform this action.");
        }
    }
}

