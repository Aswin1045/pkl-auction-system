package com.pklauction.repository;

import com.pklauction.domain.Enums;
import com.pklauction.domain.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findByPlayerKey(String playerKey);
    List<Player> findByNormalizedName(String normalizedName);
    Optional<Player> findByNormalizedNameAndPreviousTeamIgnoreCase(String normalizedName, String previousTeam);
    List<Player> findByPosition(Enums.Position position);
    List<Player> findByStatus(Enums.PlayerStatus status);
    long countByPosition(Enums.Position position);
    long countByStatus(Enums.PlayerStatus status);
    long countByRosterStatus(String rosterStatus);
    long countByProfileImageUrlIsNull();
    long countByStatsVerifiedTrue();
}

