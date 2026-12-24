package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "auction_results")
public class AuctionResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auction_id", nullable = false)
    private Auction auction;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auction_player_id", nullable = false, unique = true)
    private AuctionPlayer auctionPlayer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "winning_team_id")
    private Team winningTeam;

    @Column(name = "final_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal finalPrice = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.AuctionOutcome outcome;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision_mode", nullable = false, length = 30)
    private Enums.DecisionMode decisionMode = Enums.DecisionMode.REAL_AUCTION;

    @Column(length = 500)
    private String notes;

    @Column(name = "decided_at", nullable = false)
    private Instant decidedAt = Instant.now();

    public AuctionResult() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Auction getAuction() { return auction; }
    public void setAuction(Auction auction) { this.auction = auction; }
    public AuctionPlayer getAuctionPlayer() { return auctionPlayer; }
    public void setAuctionPlayer(AuctionPlayer auctionPlayer) { this.auctionPlayer = auctionPlayer; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public Team getWinningTeam() { return winningTeam; }
    public void setWinningTeam(Team winningTeam) { this.winningTeam = winningTeam; }
    public BigDecimal getFinalPrice() { return finalPrice; }
    public void setFinalPrice(BigDecimal finalPrice) { this.finalPrice = finalPrice; }
    public Enums.AuctionOutcome getOutcome() { return outcome; }
    public void setOutcome(Enums.AuctionOutcome outcome) { this.outcome = outcome; }
    public Enums.DecisionMode getDecisionMode() { return decisionMode; }
    public void setDecisionMode(Enums.DecisionMode decisionMode) { this.decisionMode = decisionMode; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
}

