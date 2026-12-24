package com.pklauction.repository;

import com.pklauction.domain.PlayerRating;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PlayerRatingRepository extends JpaRepository<PlayerRating, Long> {
    Optional<PlayerRating> findByPlayerId(Long playerId);
    List<PlayerRating> findAllByOrderByOverallRatingDesc();
}

