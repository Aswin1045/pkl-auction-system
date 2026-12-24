package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "game_rooms")
public class GameRoom {

    public enum GameMode { SINGLE_PLAYER, PRIVATE_MULTIPLAYER, PUBLIC_MULTIPLAYER }
    public enum Privacy { PRIVATE, PUBLIC }
    public enum RoomStatus { LOBBY, LIVE, PAUSED, COMPLETED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_code", nullable = false, unique = true, length = 10)
    private String roomCode;

    @Column(name = "room_name", nullable = false, length = 120)
    private String roomName;

    @Enumerated(EnumType.STRING)
    @Column(name = "game_mode", nullable = false, length = 30)
    private GameMode gameMode = GameMode.PRIVATE_MULTIPLAYER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Privacy privacy = Privacy.PRIVATE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.LOBBY;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "host_user_id", nullable = false)
    private User hostUser;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "auction_id", nullable = false)
    private Auction auction;

    @Column(name = "max_participants", nullable = false)
    private Integer maxParticipants = 6;

    @Column(name = "num_teams", nullable = false)
    private Integer numTeams = 6;

    @Column(name = "initial_purse", nullable = false, precision = 12, scale = 2)
    private BigDecimal initialPurse = BigDecimal.valueOf(500.00);

    @Column(name = "auction_type", nullable = false, length = 30)
    private String auctionType = "STANDARD";

    @Column(name = "min_bid_increment", nullable = false, precision = 12, scale = 2)
    private BigDecimal minBidIncrement = BigDecimal.valueOf(5.00);

    @Column(name = "timer_seconds", nullable = false)
    private Integer timerSeconds = 45;

    @Column(name = "max_squad_size", nullable = false)
    private Integer maxSquadSize = 25;

    @Column(name = "min_squad_size", nullable = false)
    private Integer minSquadSize = 18;

    @Column(name = "min_foreign_players", nullable = false)
    private Integer minForeignPlayers = 2;

    @Column(name = "max_foreign_players", nullable = false)
    private Integer maxForeignPlayers = 4;

    @Column(name = "player_pool_type", nullable = false, length = 30)
    private String playerPoolType = "ALL";

    @Column(name = "shared_team_mode", nullable = false)
    private boolean sharedTeamMode = false;

    @Column(name = "auto_progress", nullable = false)
    private boolean autoProgress = false;

    @Column(name = "chat_enabled", nullable = false)
    private boolean chatEnabled = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public GameRoom() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public GameMode getGameMode() { return gameMode; }
    public void setGameMode(GameMode gameMode) { this.gameMode = gameMode; }
    public Privacy getPrivacy() { return privacy; }
    public void setPrivacy(Privacy privacy) { this.privacy = privacy; }
    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }
    public User getHostUser() { return hostUser; }
    public void setHostUser(User hostUser) { this.hostUser = hostUser; }
    public Auction getAuction() { return auction; }
    public void setAuction(Auction auction) { this.auction = auction; }
    public Integer getMaxParticipants() { return maxParticipants; }
    public void setMaxParticipants(Integer maxParticipants) { this.maxParticipants = maxParticipants; }
    public Integer getNumTeams() { return numTeams; }
    public void setNumTeams(Integer numTeams) { this.numTeams = numTeams; }
    public BigDecimal getInitialPurse() { return initialPurse; }
    public void setInitialPurse(BigDecimal initialPurse) { this.initialPurse = initialPurse; }
    public String getAuctionType() { return auctionType; }
    public void setAuctionType(String auctionType) { this.auctionType = auctionType; }
    public BigDecimal getMinBidIncrement() { return minBidIncrement; }
    public void setMinBidIncrement(BigDecimal minBidIncrement) { this.minBidIncrement = minBidIncrement; }
    public Integer getTimerSeconds() { return timerSeconds; }
    public void setTimerSeconds(Integer timerSeconds) { this.timerSeconds = timerSeconds; }
    public Integer getMaxSquadSize() { return maxSquadSize; }
    public void setMaxSquadSize(Integer maxSquadSize) { this.maxSquadSize = maxSquadSize; }
    public Integer getMinSquadSize() { return minSquadSize; }
    public void setMinSquadSize(Integer minSquadSize) { this.minSquadSize = minSquadSize; }
    public Integer getMinForeignPlayers() { return minForeignPlayers; }
    public void setMinForeignPlayers(Integer minForeignPlayers) { this.minForeignPlayers = minForeignPlayers; }
    public Integer getMaxForeignPlayers() { return maxForeignPlayers; }
    public void setMaxForeignPlayers(Integer maxForeignPlayers) { this.maxForeignPlayers = maxForeignPlayers; }
    public String getPlayerPoolType() { return playerPoolType; }
    public void setPlayerPoolType(String playerPoolType) { this.playerPoolType = playerPoolType; }
    public boolean isSharedTeamMode() { return sharedTeamMode; }
    public void setSharedTeamMode(boolean sharedTeamMode) { this.sharedTeamMode = sharedTeamMode; }
    public boolean isAutoProgress() { return autoProgress; }
    public void setAutoProgress(boolean autoProgress) { this.autoProgress = autoProgress; }
    public boolean isChatEnabled() { return chatEnabled; }
    public void setChatEnabled(boolean chatEnabled) { this.chatEnabled = chatEnabled; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

