package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "auction_players", uniqueConstraints = {
    @UniqueConstraint(name = "uq_auction_player", columnNames = {"auction_id", "player_id"})
})
public class AuctionPlayer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auction_id", nullable = false)
    private Auction auction;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "lot_order", nullable = false)
    private Integer lotOrder;

    @Column(name = "base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "current_bid", nullable = false, precision = 12, scale = 2)
    private BigDecimal currentBid = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "highest_team_id")
    private Team highestTeam;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.LotStatus status = Enums.LotStatus.QUEUED;

    @Column(name = "lot_ends_at")
    private Instant lotEndsAt;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    public AuctionPlayer() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Auction getAuction() { return auction; }
    public void setAuction(Auction auction) { this.auction = auction; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public Integer getLotOrder() { return lotOrder; }
    public void setLotOrder(Integer lotOrder) { this.lotOrder = lotOrder; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public BigDecimal getCurrentBid() { return currentBid; }
    public void setCurrentBid(BigDecimal currentBid) { this.currentBid = currentBid; }
    public Team getHighestTeam() { return highestTeam; }
    public void setHighestTeam(Team highestTeam) { this.highestTeam = highestTeam; }
    public Enums.LotStatus getStatus() { return status; }
    public void setStatus(Enums.LotStatus status) { this.status = status; }
    public Instant getLotEndsAt() { return lotEndsAt; }
    public void setLotEndsAt(Instant lotEndsAt) { this.lotEndsAt = lotEndsAt; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}

