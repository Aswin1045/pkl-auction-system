package com.pklauction.repository;

import com.pklauction.domain.TeamSquad;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TeamSquadRepository extends JpaRepository<TeamSquad, Long> {
    List<TeamSquad> findByTeamIdOrderByPurchasePriceDesc(Long teamId);
    Optional<TeamSquad> findByPlayerId(Long playerId);
    boolean existsByPlayerId(Long playerId);
    long countByTeamId(Long teamId);
}

