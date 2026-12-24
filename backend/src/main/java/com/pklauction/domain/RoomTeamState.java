package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "room_team_states", uniqueConstraints = {
    @UniqueConstraint(name = "uq_room_team", columnNames = {"room_id", "team_id"})
})
public class RoomTeamState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private GameRoom room;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "initial_purse", nullable = false, precision = 12, scale = 2)
    private BigDecimal initialPurse;

    @Column(name = "remaining_purse", nullable = false, precision = 12, scale = 2)
    private BigDecimal remainingPurse;

    @Column(name = "total_spending", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalSpending = BigDecimal.ZERO;

    @Column(name = "squad_size", nullable = false)
    private Integer squadSize = 0;

    @Column(name = "raiders_count", nullable = false)
    private Integer raidersCount = 0;

    @Column(name = "defenders_count", nullable = false)
    private Integer defendersCount = 0;

    @Column(name = "all_rounders_count", nullable = false)
    private Integer allRoundersCount = 0;

    @Column(name = "foreign_players_count", nullable = false)
    private Integer foreignPlayersCount = 0;

    @Column(name = "indian_players_count", nullable = false)
    private Integer indianPlayersCount = 0;

    @Column(name = "total_rating_sum", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalRatingSum = BigDecimal.ZERO;

    public RoomTeamState() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public GameRoom getRoom() { return room; }
    public void setRoom(GameRoom room) { this.room = room; }
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
    public BigDecimal getInitialPurse() { return initialPurse; }
    public void setInitialPurse(BigDecimal initialPurse) { this.initialPurse = initialPurse; }
    public BigDecimal getRemainingPurse() { return remainingPurse; }
    public void setRemainingPurse(BigDecimal remainingPurse) { this.remainingPurse = remainingPurse; }
    public BigDecimal getTotalSpending() { return totalSpending; }
    public void setTotalSpending(BigDecimal totalSpending) { this.totalSpending = totalSpending; }
    public Integer getSquadSize() { return squadSize; }
    public void setSquadSize(Integer squadSize) { this.squadSize = squadSize; }
    public Integer getRaidersCount() { return raidersCount; }
    public void setRaidersCount(Integer raidersCount) { this.raidersCount = raidersCount; }
    public Integer getDefendersCount() { return defendersCount; }
    public void setDefendersCount(Integer defendersCount) { this.defendersCount = defendersCount; }
    public Integer getAllRoundersCount() { return allRoundersCount; }
    public void setAllRoundersCount(Integer allRoundersCount) { this.allRoundersCount = allRoundersCount; }
    public Integer getForeignPlayersCount() { return foreignPlayersCount; }
    public void setForeignPlayersCount(Integer foreignPlayersCount) { this.foreignPlayersCount = foreignPlayersCount; }
    public Integer getIndianPlayersCount() { return indianPlayersCount; }
    public void setIndianPlayersCount(Integer indianPlayersCount) { this.indianPlayersCount = indianPlayersCount; }
    public BigDecimal getTotalRatingSum() { return totalRatingSum; }
    public void setTotalRatingSum(BigDecimal totalRatingSum) { this.totalRatingSum = totalRatingSum; }
}

