package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "teams")
public class Team {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_name", nullable = false, unique = true, length = 100)
    private String teamName;

    @Column(name = "short_code", nullable = false, unique = true, length = 10)
    private String shortCode;

    @Column(name = "owner_name", nullable = false, length = 120)
    private String ownerName;

    @Column(length = 80)
    private String city;

    @Column(name = "primary_color", nullable = false, length = 20)
    private String primaryColor = "#1E3A8A";

    @Column(name = "accent_color", nullable = false, length = 20)
    private String accentColor = "#F97316";

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "initial_purse", nullable = false, precision = 12, scale = 2)
    private BigDecimal initialPurse = BigDecimal.valueOf(500.00);

    @Column(name = "remaining_purse", nullable = false, precision = 12, scale = 2)
    private BigDecimal remainingPurse = BigDecimal.valueOf(500.00);

    @Column(name = "total_spending", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalSpending = BigDecimal.ZERO;

    @Column(name = "target_raiders", nullable = false)
    private Integer targetRaiders = 6;

    @Column(name = "target_defenders", nullable = false)
    private Integer targetDefenders = 7;

    @Column(name = "target_all_rounders", nullable = false)
    private Integer targetAllRounders = 3;

    @Column(name = "max_squad_size", nullable = false)
    private Integer maxSquadSize = 25;

    @Column(name = "min_squad_size", nullable = false)
    private Integer minSquadSize = 18;

    @Column(name = "min_foreign_players", nullable = false)
    private Integer minForeignPlayers = 2;

    @Column(name = "max_foreign_players", nullable = false)
    private Integer maxForeignPlayers = 4;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Team() {}

    public Team(String teamName, String shortCode, String ownerName, String city,
                String primaryColor, String accentColor, BigDecimal initialPurse) {
        this.teamName = teamName;
        this.shortCode = shortCode;
        this.ownerName = ownerName;
        this.city = city;
        this.primaryColor = primaryColor;
        this.accentColor = accentColor;
        this.initialPurse = initialPurse;
        this.remainingPurse = initialPurse;
        this.totalSpending = BigDecimal.ZERO;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String shortCode) { this.shortCode = shortCode; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getPrimaryColor() { return primaryColor; }
    public void setPrimaryColor(String primaryColor) { this.primaryColor = primaryColor; }
    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public BigDecimal getInitialPurse() { return initialPurse; }
    public void setInitialPurse(BigDecimal initialPurse) { this.initialPurse = initialPurse; }
    public BigDecimal getRemainingPurse() { return remainingPurse; }
    public void setRemainingPurse(BigDecimal remainingPurse) { this.remainingPurse = remainingPurse; }
    public BigDecimal getTotalSpending() { return totalSpending; }
    public void setTotalSpending(BigDecimal totalSpending) { this.totalSpending = totalSpending; }
    public Integer getTargetRaiders() { return targetRaiders; }
    public void setTargetRaiders(Integer targetRaiders) { this.targetRaiders = targetRaiders; }
    public Integer getTargetDefenders() { return targetDefenders; }
    public void setTargetDefenders(Integer targetDefenders) { this.targetDefenders = targetDefenders; }
    public Integer getTargetAllRounders() { return targetAllRounders; }
    public void setTargetAllRounders(Integer targetAllRounders) { this.targetAllRounders = targetAllRounders; }
    public Integer getMaxSquadSize() { return maxSquadSize; }
    public void setMaxSquadSize(Integer maxSquadSize) { this.maxSquadSize = maxSquadSize; }
    public Integer getMinSquadSize() { return minSquadSize; }
    public void setMinSquadSize(Integer minSquadSize) { this.minSquadSize = minSquadSize; }
    public Integer getMinForeignPlayers() { return minForeignPlayers; }
    public void setMinForeignPlayers(Integer minForeignPlayers) { this.minForeignPlayers = minForeignPlayers; }
    public Integer getMaxForeignPlayers() { return maxForeignPlayers; }
    public void setMaxForeignPlayers(Integer maxForeignPlayers) { this.maxForeignPlayers = maxForeignPlayers; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

