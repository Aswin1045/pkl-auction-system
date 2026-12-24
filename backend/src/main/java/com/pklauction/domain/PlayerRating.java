package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "player_ratings")
public class PlayerRating {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false, unique = true)
    private Player player;

    @Column(name = "overall_rating", nullable = false, precision = 6, scale = 2)
    private BigDecimal overallRating;

    @Column(name = "raid_rating", nullable = false, precision = 6, scale = 2)
    private BigDecimal raidRating;

    @Column(name = "defense_rating", nullable = false, precision = 6, scale = 2)
    private BigDecimal defenseRating;

    @Column(name = "consistency_rating", nullable = false, precision = 6, scale = 2)
    private BigDecimal consistencyRating;

    @Column(name = "match_participation_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal matchParticipationScore;

    @Column(name = "rating_category", nullable = false, length = 30)
    private String ratingCategory;

    @Column(name = "fitness_indicator", nullable = false, length = 60)
    private String fitnessIndicator = "Data-dependent";

    @Column(name = "calculation_breakdown", columnDefinition = "TEXT")
    private String calculationBreakdown;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_source", nullable = false, length = 40)
    private Enums.DataSource dataSource = Enums.DataSource.STATISTICALLY_CALCULATED;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt = Instant.now();

    public PlayerRating() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public BigDecimal getOverallRating() { return overallRating; }
    public void setOverallRating(BigDecimal overallRating) { this.overallRating = overallRating; }
    public BigDecimal getRaidRating() { return raidRating; }
    public void setRaidRating(BigDecimal raidRating) { this.raidRating = raidRating; }
    public BigDecimal getDefenseRating() { return defenseRating; }
    public void setDefenseRating(BigDecimal defenseRating) { this.defenseRating = defenseRating; }
    public BigDecimal getConsistencyRating() { return consistencyRating; }
    public void setConsistencyRating(BigDecimal consistencyRating) { this.consistencyRating = consistencyRating; }
    public BigDecimal getMatchParticipationScore() { return matchParticipationScore; }
    public void setMatchParticipationScore(BigDecimal matchParticipationScore) { this.matchParticipationScore = matchParticipationScore; }
    public String getRatingCategory() { return ratingCategory; }
    public void setRatingCategory(String ratingCategory) { this.ratingCategory = ratingCategory; }
    public String getFitnessIndicator() { return fitnessIndicator; }
    public void setFitnessIndicator(String fitnessIndicator) { this.fitnessIndicator = fitnessIndicator; }
    public String getCalculationBreakdown() { return calculationBreakdown; }
    public void setCalculationBreakdown(String calculationBreakdown) { this.calculationBreakdown = calculationBreakdown; }
    public Enums.DataSource getDataSource() { return dataSource; }
    public void setDataSource(Enums.DataSource dataSource) { this.dataSource = dataSource; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
}

