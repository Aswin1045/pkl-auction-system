package com.pklauction.repository;

import com.pklauction.domain.PlayerPrediction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PlayerPredictionRepository extends JpaRepository<PlayerPrediction, Long> {
    Optional<PlayerPrediction> findByPlayerId(Long playerId);
}

