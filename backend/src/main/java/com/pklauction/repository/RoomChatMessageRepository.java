package com.pklauction.repository;

import com.pklauction.domain.RoomChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RoomChatMessageRepository extends JpaRepository<RoomChatMessage, Long> {
    List<RoomChatMessage> findTop60ByRoomIdOrderByCreatedAtDesc(Long roomId);
    Optional<RoomChatMessage> findFirstByRoomIdAndSenderUserIdAndMessageTypeOrderByCreatedAtDesc(
        Long roomId,
        Long senderUserId,
        RoomChatMessage.MessageType type
    );
}

