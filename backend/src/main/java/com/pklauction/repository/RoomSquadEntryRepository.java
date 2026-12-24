package com.pklauction.repository;

import com.pklauction.domain.RoomSquadEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RoomSquadEntryRepository extends JpaRepository<RoomSquadEntry, Long> {
    List<RoomSquadEntry> findByRoomIdOrderByAcquiredAtDesc(Long roomId);
    List<RoomSquadEntry> findByRoomIdAndTeamIdOrderByPurchasePriceDesc(Long roomId, Long teamId);
    boolean existsByRoomIdAndPlayerId(Long roomId, Long playerId);
}

