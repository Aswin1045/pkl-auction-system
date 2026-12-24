package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "player_statistics")
public class PlayerStatistics {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false, length = 40)
    private String season = "Season 11";

    @Column(name = "matches_played", nullable = false)
    private Integer matchesPlayed = 0;

    @Column(name = "total_raid_points", nullable = false)
    private Integer totalRaidPoints = 0;

    @Column(name = "total_tackle_points", nullable = false)
    private Integer totalTacklePoints = 0;

    @Column(name = "successful_raids", nullable = false)
    private Integer successfulRaids = 0;

    @Column(name = "unsuccessful_raids", nullable = false)
    private Integer unsuccessfulRaids = 0;

    @Column(name = "successful_tackles", nullable = false)
    private Integer successfulTackles = 0;

    @Column(name = "super_raids", nullable = false)
    private Integer superRaids = 0;

    @Column(name = "super_tackles", nullable = false)
    private Integer superTackles = 0;

    @Column(name = "raid_success_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal raidSuccessRate = BigDecimal.ZERO;

    @Column(name = "tackle_success_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal tackleSuccessRate = BigDecimal.ZERO;

    @Column(name = "average_raid_points", nullable = false, precision = 6, scale = 2)
    private BigDecimal averageRaidPoints = BigDecimal.ZERO;

    @Column(name = "average_tackle_points", nullable = false, precision = 6, scale = 2)
    private BigDecimal averageTacklePoints = BigDecimal.ZERO;

    @Column(name = "consistency_input", nullable = false, precision = 6, scale = 2)
    private BigDecimal consistencyInput = BigDecimal.valueOf(75.00);

    @Enumerated(EnumType.STRING)
    @Column(name = "data_source", nullable = false, length = 40)
    private Enums.DataSource dataSource = Enums.DataSource.DEMONSTRATION_DATA;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public PlayerStatistics() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public Integer getMatchesPlayed() { return matchesPlayed; }
    public void setMatchesPlayed(Integer matchesPlayed) { this.matchesPlayed = matchesPlayed; }
    public Integer getTotalRaidPoints() { return totalRaidPoints; }
    public void setTotalRaidPoints(Integer totalRaidPoints) { this.totalRaidPoints = totalRaidPoints; }
    public Integer getTotalTacklePoints() { return totalTacklePoints; }
    public void setTotalTacklePoints(Integer totalTacklePoints) { this.totalTacklePoints = totalTacklePoints; }
    public Integer getSuccessfulRaids() { return successfulRaids; }
    public void setSuccessfulRaids(Integer successfulRaids) { this.successfulRaids = successfulRaids; }
    public Integer getUnsuccessfulRaids() { return unsuccessfulRaids; }
    public void setUnsuccessfulRaids(Integer unsuccessfulRaids) { this.unsuccessfulRaids = unsuccessfulRaids; }
    public Integer getSuccessfulTackles() { return successfulTackles; }
    public void setSuccessfulTackles(Integer successfulTackles) { this.successfulTackles = successfulTackles; }
    public Integer getSuperRaids() { return superRaids; }
    public void setSuperRaids(Integer superRaids) { this.superRaids = superRaids; }
    public Integer getSuperTackles() { return superTackles; }
    public void setSuperTackles(Integer superTackles) { this.superTackles = superTackles; }
    public BigDecimal getRaidSuccessRate() { return raidSuccessRate; }
    public void setRaidSuccessRate(BigDecimal raidSuccessRate) { this.raidSuccessRate = raidSuccessRate; }
    public BigDecimal getTackleSuccessRate() { return tackleSuccessRate; }
    public void setTackleSuccessRate(BigDecimal tackleSuccessRate) { this.tackleSuccessRate = tackleSuccessRate; }
    public BigDecimal getAverageRaidPoints() { return averageRaidPoints; }
    public void setAverageRaidPoints(BigDecimal averageRaidPoints) { this.averageRaidPoints = averageRaidPoints; }
    public BigDecimal getAverageTacklePoints() { return averageTacklePoints; }
    public void setAverageTacklePoints(BigDecimal averageTacklePoints) { this.averageTacklePoints = averageTacklePoints; }
    public BigDecimal getConsistencyInput() { return consistencyInput; }
    public void setConsistencyInput(BigDecimal consistencyInput) { this.consistencyInput = consistencyInput; }
    public Enums.DataSource getDataSource() { return dataSource; }
    public void setDataSource(Enums.DataSource dataSource) { this.dataSource = dataSource; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

