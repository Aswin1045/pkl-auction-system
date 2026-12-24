package com.pklauction.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "team_recommendations")
public class TeamRecommendation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "suitability_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal suitabilityScore;

    @Column(name = "budget_fit", nullable = false, length = 30)
    private String budgetFit;

    @Column(name = "position_need", nullable = false, length = 30)
    private String positionNeed;

    @Column(name = "squad_balance_fit", nullable = false, length = 30)
    private String squadBalanceFit;

    @Column(nullable = false, length = 600)
    private String explanation;

    @Column(name = "provenance_label", nullable = false, length = 40)
    private String provenanceLabel = "AI_RECOMMENDATION";

    @Column(name = "computed_at", nullable = false)
    private Instant computedAt = Instant.now();

    public TeamRecommendation() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
    public BigDecimal getSuitabilityScore() { return suitabilityScore; }
    public void setSuitabilityScore(BigDecimal suitabilityScore) { this.suitabilityScore = suitabilityScore; }
    public String getBudgetFit() { return budgetFit; }
    public void setBudgetFit(String budgetFit) { this.budgetFit = budgetFit; }
    public String getPositionNeed() { return positionNeed; }
    public void setPositionNeed(String positionNeed) { this.positionNeed = positionNeed; }
    public String getSquadBalanceFit() { return squadBalanceFit; }
    public void setSquadBalanceFit(String squadBalanceFit) { this.squadBalanceFit = squadBalanceFit; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public String getProvenanceLabel() { return provenanceLabel; }
    public void setProvenanceLabel(String provenanceLabel) { this.provenanceLabel = provenanceLabel; }
    public Instant getComputedAt() { return computedAt; }
    public void setComputedAt(Instant computedAt) { this.computedAt = computedAt; }
}

