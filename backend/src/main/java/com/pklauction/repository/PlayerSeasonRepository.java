package com.pklauction.repository;

import com.pklauction.domain.PlayerSeason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface PlayerSeasonRepository extends JpaRepository<PlayerSeason, Long> {
    List<PlayerSeason> findByPlayerIdOrderBySeasonDesc(Long playerId);
    List<PlayerSeason> findBySeasonIgnoreCase(String season);
    List<PlayerSeason> findByTeamNameIgnoreCaseAndSeasonIgnoreCase(String teamName, String season);
    Optional<PlayerSeason> findByPlayerIdAndSeasonIgnoreCaseAndTeamNameIgnoreCase(Long playerId, String season, String teamName);

    @Query("SELECT DISTINCT ps.season FROM PlayerSeason ps ORDER BY ps.season DESC")
    List<String> findDistinctSeasons();
}

