package com.pklauction.repository;

import com.pklauction.domain.TeamRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeamRecommendationRepository extends JpaRepository<TeamRecommendation, Long> {
    List<TeamRecommendation> findByPlayerIdOrderBySuitabilityScoreDesc(Long playerId);
    void deleteByPlayerId(Long playerId);
}

