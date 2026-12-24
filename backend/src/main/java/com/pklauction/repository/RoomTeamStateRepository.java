package com.pklauction.repository;

import com.pklauction.domain.RoomTeamState;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RoomTeamStateRepository extends JpaRepository<RoomTeamState, Long> {
    List<RoomTeamState> findByRoomIdOrderByTeamTeamNameAsc(Long roomId);
    Optional<RoomTeamState> findByRoomIdAndTeamId(Long roomId, Long teamId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rts FROM RoomTeamState rts WHERE rts.room.id = :roomId AND rts.team.id = :teamId")
    Optional<RoomTeamState> findForUpdate(@Param("roomId") Long roomId, @Param("teamId") Long teamId);
}

