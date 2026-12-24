package com.pklauction.repository;

import com.pklauction.domain.GameRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GameRoomRepository extends JpaRepository<GameRoom, Long> {
    Optional<GameRoom> findByRoomCodeIgnoreCase(String roomCode);
    Optional<GameRoom> findByAuctionId(Long auctionId);
    boolean existsByRoomCodeIgnoreCase(String roomCode);
    List<GameRoom> findByPrivacyAndStatusInOrderByCreatedAtDesc(
        GameRoom.Privacy privacy,
        List<GameRoom.RoomStatus> statuses
    );
    List<GameRoom> findAllByOrderByCreatedAtDesc();
}

