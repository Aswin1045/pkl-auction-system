package com.pklauction.repository;

import com.pklauction.domain.PlayerStatistics;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PlayerStatisticsRepository extends JpaRepository<PlayerStatistics, Long> {
    List<PlayerStatistics> findByPlayerIdOrderByUpdatedAtDesc(Long playerId);
    Optional<PlayerStatistics> findFirstByPlayerIdOrderByUpdatedAtDesc(Long playerId);
}

