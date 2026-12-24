package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "auctions")
public class Auction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 40)
    private String season = "Season 12 Demo";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.AuctionStatus status = Enums.AuctionStatus.DRAFT;

    @Column(name = "bid_increment", nullable = false, precision = 12, scale = 2)
    private BigDecimal bidIncrement = BigDecimal.valueOf(5.00);

    @Column(name = "timer_seconds", nullable = false)
    private Integer timerSeconds = 45;

    @Column(name = "ai_draft_mode_enabled", nullable = false)
    private boolean aiDraftModeEnabled = false;

    @Column(name = "current_auction_player_id")
    private Long currentAuctionPlayerId;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Auction() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public Enums.AuctionStatus getStatus() { return status; }
    public void setStatus(Enums.AuctionStatus status) { this.status = status; }
    public BigDecimal getBidIncrement() { return bidIncrement; }
    public void setBidIncrement(BigDecimal bidIncrement) { this.bidIncrement = bidIncrement; }
    public Integer getTimerSeconds() { return timerSeconds; }
    public void setTimerSeconds(Integer timerSeconds) { this.timerSeconds = timerSeconds; }
    public boolean isAiDraftModeEnabled() { return aiDraftModeEnabled; }
    public void setAiDraftModeEnabled(boolean aiDraftModeEnabled) { this.aiDraftModeEnabled = aiDraftModeEnabled; }
    public Long getCurrentAuctionPlayerId() { return currentAuctionPlayerId; }
    public void setCurrentAuctionPlayerId(Long currentAuctionPlayerId) { this.currentAuctionPlayerId = currentAuctionPlayerId; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

