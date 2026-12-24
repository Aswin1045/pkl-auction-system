package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "player_seasons", uniqueConstraints = {
    @UniqueConstraint(name = "uq_player_season_team", columnNames = {"player_id", "season", "team_name"})
})
public class PlayerSeason {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false, length = 40)
    private String season;

    @Column(name = "team_name", nullable = false, length = 100)
    private String teamName;

    @Column(name = "roster_category", nullable = false, length = 30)
    private String rosterCategory = "ACTIVE_SQUAD";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.Position position;

    @Column(name = "base_price", precision = 12, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "sold_price", precision = 12, scale = 2)
    private BigDecimal soldPrice;

    @Column(name = "source_url", length = 600)
    private String sourceUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_source", nullable = false, length = 40)
    private Enums.DataSource dataSource = Enums.DataSource.OFFICIALLY_SOURCED;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public PlayerSeason() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    public String getRosterCategory() { return rosterCategory; }
    public void setRosterCategory(String rosterCategory) { this.rosterCategory = rosterCategory; }
    public Enums.Position getPosition() { return position; }
    public void setPosition(Enums.Position position) { this.position = position; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public BigDecimal getSoldPrice() { return soldPrice; }
    public void setSoldPrice(BigDecimal soldPrice) { this.soldPrice = soldPrice; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public Enums.DataSource getDataSource() { return dataSource; }
    public void setDataSource(Enums.DataSource dataSource) { this.dataSource = dataSource; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

