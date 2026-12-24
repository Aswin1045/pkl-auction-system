package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "players")
public class Player {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_key", unique = true, length = 100)
    private String playerKey;

    @Column(name = "player_name", nullable = false, length = 140)
    private String playerName;

    @Column(name = "normalized_name", length = 160)
    private String normalizedName;

    @Column(name = "profile_image_url", length = 600)
    private String profileImageUrl;

    @Column(name = "profile_source_url", length = 600)
    private String profileSourceUrl;

    @Column(name = "image_source_note", length = 300)
    private String imageSourceNote;

    @Column
    private Integer age;

    @Column(name = "active_season", length = 40)
    private String activeSeason = "Season 11";

    @Column(name = "roster_status", length = 30)
    private String rosterStatus = "ACTIVE_SQUAD";

    @Column(name = "stats_verified", nullable = false)
    private boolean statsVerified = false;

    @Column(nullable = false, length = 60)
    private String nationality;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.Position position;

    @Column(nullable = false, length = 10)
    private String category = "B";

    @Column(name = "previous_team", length = 100)
    private String previousTeam;

    @Column(name = "base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice = BigDecimal.valueOf(20.00);

    @Column(name = "historical_auction_price", precision = 12, scale = 2)
    private BigDecimal historicalAuctionPrice;

    @Column(name = "has_verified_auction_price", nullable = false)
    private boolean hasVerifiedAuctionPrice = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_source", nullable = false, length = 40)
    private Enums.DataSource dataSource = Enums.DataSource.DEMONSTRATION_DATA;

    @Column(length = 600)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.PlayerStatus status = Enums.PlayerStatus.AVAILABLE;

    @Column(length = 500)
    private String strengths;

    @Column(length = 500)
    private String weaknesses;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Player() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlayerKey() { return playerKey; }
    public void setPlayerKey(String playerKey) { this.playerKey = playerKey; }
    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }
    public String getNormalizedName() { return normalizedName; }
    public void setNormalizedName(String normalizedName) { this.normalizedName = normalizedName; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
    public String getProfileSourceUrl() { return profileSourceUrl; }
    public void setProfileSourceUrl(String profileSourceUrl) { this.profileSourceUrl = profileSourceUrl; }
    public String getImageSourceNote() { return imageSourceNote; }
    public void setImageSourceNote(String imageSourceNote) { this.imageSourceNote = imageSourceNote; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    public String getActiveSeason() { return activeSeason; }
    public void setActiveSeason(String activeSeason) { this.activeSeason = activeSeason; }
    public String getRosterStatus() { return rosterStatus; }
    public void setRosterStatus(String rosterStatus) { this.rosterStatus = rosterStatus; }
    public boolean isStatsVerified() { return statsVerified; }
    public void setStatsVerified(boolean statsVerified) { this.statsVerified = statsVerified; }
    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }
    public Enums.Position getPosition() { return position; }
    public void setPosition(Enums.Position position) { this.position = position; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getPreviousTeam() { return previousTeam; }
    public void setPreviousTeam(String previousTeam) { this.previousTeam = previousTeam; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public BigDecimal getHistoricalAuctionPrice() { return historicalAuctionPrice; }
    public void setHistoricalAuctionPrice(BigDecimal historicalAuctionPrice) { this.historicalAuctionPrice = historicalAuctionPrice; }
    public boolean isHasVerifiedAuctionPrice() { return hasVerifiedAuctionPrice; }
    public void setHasVerifiedAuctionPrice(boolean hasVerifiedAuctionPrice) { this.hasVerifiedAuctionPrice = hasVerifiedAuctionPrice; }
    public Enums.DataSource getDataSource() { return dataSource; }
    public void setDataSource(Enums.DataSource dataSource) { this.dataSource = dataSource; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Enums.PlayerStatus getStatus() { return status; }
    public void setStatus(Enums.PlayerStatus status) { this.status = status; }
    public String getStrengths() { return strengths; }
    public void setStrengths(String strengths) { this.strengths = strengths; }
    public String getWeaknesses() { return weaknesses; }
    public void setWeaknesses(String weaknesses) { this.weaknesses = weaknesses; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

