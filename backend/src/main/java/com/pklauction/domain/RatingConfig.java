package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "rating_configs")
public class RatingConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "config_name", nullable = false, unique = true, length = 60)
    private String configName = "DEFAULT";

    @Column(name = "raider_raid_sr_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal raiderRaidSrWeight = BigDecimal.valueOf(30.00);

    @Column(name = "raider_avg_raid_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal raiderAvgRaidWeight = BigDecimal.valueOf(25.00);

    @Column(name = "raider_total_raid_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal raiderTotalRaidWeight = BigDecimal.valueOf(20.00);

    @Column(name = "raider_consistency_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal raiderConsistencyWeight = BigDecimal.valueOf(15.00);

    @Column(name = "raider_matches_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal raiderMatchesWeight = BigDecimal.valueOf(10.00);

    @Column(name = "defender_tackle_sr_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal defenderTackleSrWeight = BigDecimal.valueOf(30.00);

    @Column(name = "defender_avg_tackle_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal defenderAvgTackleWeight = BigDecimal.valueOf(25.00);

    @Column(name = "defender_total_tackle_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal defenderTotalTackleWeight = BigDecimal.valueOf(20.00);

    @Column(name = "defender_consistency_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal defenderConsistencyWeight = BigDecimal.valueOf(15.00);

    @Column(name = "defender_matches_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal defenderMatchesWeight = BigDecimal.valueOf(10.00);

    @Column(name = "allrounder_raid_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal allrounderRaidWeight = BigDecimal.valueOf(40.00);

    @Column(name = "allrounder_defense_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal allrounderDefenseWeight = BigDecimal.valueOf(40.00);

    @Column(name = "allrounder_consistency_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal allrounderConsistencyWeight = BigDecimal.valueOf(10.00);

    @Column(name = "allrounder_matches_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal allrounderMatchesWeight = BigDecimal.valueOf(10.00);

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public RatingConfig() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigName() { return configName; }
    public void setConfigName(String configName) { this.configName = configName; }
    public BigDecimal getRaiderRaidSrWeight() { return raiderRaidSrWeight; }
    public void setRaiderRaidSrWeight(BigDecimal v) { this.raiderRaidSrWeight = v; }
    public BigDecimal getRaiderAvgRaidWeight() { return raiderAvgRaidWeight; }
    public void setRaiderAvgRaidWeight(BigDecimal v) { this.raiderAvgRaidWeight = v; }
    public BigDecimal getRaiderTotalRaidWeight() { return raiderTotalRaidWeight; }
    public void setRaiderTotalRaidWeight(BigDecimal v) { this.raiderTotalRaidWeight = v; }
    public BigDecimal getRaiderConsistencyWeight() { return raiderConsistencyWeight; }
    public void setRaiderConsistencyWeight(BigDecimal v) { this.raiderConsistencyWeight = v; }
    public BigDecimal getRaiderMatchesWeight() { return raiderMatchesWeight; }
    public void setRaiderMatchesWeight(BigDecimal v) { this.raiderMatchesWeight = v; }
    public BigDecimal getDefenderTackleSrWeight() { return defenderTackleSrWeight; }
    public void setDefenderTackleSrWeight(BigDecimal v) { this.defenderTackleSrWeight = v; }
    public BigDecimal getDefenderAvgTackleWeight() { return defenderAvgTackleWeight; }
    public void setDefenderAvgTackleWeight(BigDecimal v) { this.defenderAvgTackleWeight = v; }
    public BigDecimal getDefenderTotalTackleWeight() { return defenderTotalTackleWeight; }
    public void setDefenderTotalTackleWeight(BigDecimal v) { this.defenderTotalTackleWeight = v; }
    public BigDecimal getDefenderConsistencyWeight() { return defenderConsistencyWeight; }
    public void setDefenderConsistencyWeight(BigDecimal v) { this.defenderConsistencyWeight = v; }
    public BigDecimal getDefenderMatchesWeight() { return defenderMatchesWeight; }
    public void setDefenderMatchesWeight(BigDecimal v) { this.defenderMatchesWeight = v; }
    public BigDecimal getAllrounderRaidWeight() { return allrounderRaidWeight; }
    public void setAllrounderRaidWeight(BigDecimal v) { this.allrounderRaidWeight = v; }
    public BigDecimal getAllrounderDefenseWeight() { return allrounderDefenseWeight; }
    public void setAllrounderDefenseWeight(BigDecimal v) { this.allrounderDefenseWeight = v; }
    public BigDecimal getAllrounderConsistencyWeight() { return allrounderConsistencyWeight; }
    public void setAllrounderConsistencyWeight(BigDecimal v) { this.allrounderConsistencyWeight = v; }
    public BigDecimal getAllrounderMatchesWeight() { return allrounderMatchesWeight; }
    public void setAllrounderMatchesWeight(BigDecimal v) { this.allrounderMatchesWeight = v; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

