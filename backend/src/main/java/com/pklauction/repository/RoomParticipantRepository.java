package com.pklauction.repository;

import com.pklauction.domain.RoomParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RoomParticipantRepository extends JpaRepository<RoomParticipant, Long> {
    List<RoomParticipant> findByRoomIdAndRemovedFalseOrderByJoinedAtAsc(Long roomId);
    Optional<RoomParticipant> findByRoomIdAndUserId(Long roomId, Long userId);
    List<RoomParticipant> findByUserIdAndRemovedFalseOrderByJoinedAtDesc(Long userId);
    long countByRoomIdAndRemovedFalse(Long roomId);
    boolean existsByRoomIdAndTeamIdAndRemovedFalseAndUserIdNot(Long roomId, Long teamId, Long userId);
}

