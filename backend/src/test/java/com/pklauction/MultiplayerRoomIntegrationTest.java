package com.pklauction;

import com.pklauction.domain.GameRoom;
import com.pklauction.dto.AuthDtos;
import com.pklauction.dto.RoomDtos;
import com.pklauction.exception.ApiException;
import com.pklauction.service.AuthService;
import com.pklauction.service.RoomService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class MultiplayerRoomIntegrationTest {

    @Autowired private RoomService roomService;
    @Autowired private AuthService authService;

    private String ensureUser(String name, String email) {
        try {
            return authService.register(new AuthDtos.RegisterRequest(name, email, "Pass@123", "VIEWER", null)).email();
        } catch (ApiException ex) {
            return email;
        }
    }

    @Test
    void fullMultiplayerLifecycleEnforcesOwnershipIsolationAndReconnect() {
        String hostEmail = ensureUser("Aswin Host", "aswin.mp@test.local");
        String friendEmail = ensureUser("Sudhan Friend", "sudhan.mp@test.local");
        String extraEmail = ensureUser("Extra Player", "extra.mp@test.local");

        // 1. Host creates a private 2-player room
        RoomDtos.RoomStateDto created = roomService.createRoom(new RoomDtos.CreateRoomRequest(
            "Friends Mega Auction",
            GameRoom.GameMode.PRIVATE_MULTIPLAYER,
            GameRoom.Privacy.PRIVATE,
            2,
            6,
            BigDecimal.valueOf(400),
            "Season 12 Baseline (₹5 Cr)",
            null,
            "Aswin Host",
            "STANDARD",
            BigDecimal.valueOf(10),
            45,
            12,
            "ELITE",
            false,
            false,
            true
        ), hostEmail);

        String code = created.roomCode();
        assertEquals(6, code.length());
        assertEquals(GameRoom.RoomStatus.LOBBY, created.status());
        assertEquals("/rooms/" + code, created.invitePath());
        assertTrue(created.participants().get(0).host());

        Long hostTeamId = created.participants().get(0).teamId();
        Long secondTeamId = created.teams().stream()
            .filter(t -> !t.teamId().equals(hostTeamId))
            .findFirst().orElseThrow().teamId();

        // 2. Friend joins; 3rd user rejected (room full)
        roomService.joinRoom(code, friendEmail);
        assertThrows(ApiException.class, () -> roomService.joinRoom(code, extraEmail));

        // 3. Duplicate team blocked when sharedTeamMode = false
        assertThrows(ApiException.class, () -> roomService.selectTeam(code, hostTeamId, friendEmail));

        // 4. Friend picks distinct team; cannot start until both Ready
        roomService.selectTeam(code, secondTeamId, friendEmail);
        assertThrows(ApiException.class, () -> roomService.startRoom(code, hostEmail));

        roomService.toggleReady(code, true, hostEmail);
        roomService.toggleReady(code, true, friendEmail);

        // Non-host cannot start
        assertThrows(ApiException.class, () -> roomService.startRoom(code, friendEmail));

        // 5. Host starts auction
        RoomDtos.RoomStateDto live = roomService.startRoom(code, hostEmail);
        assertEquals(GameRoom.RoomStatus.LIVE, live.status());
        assertNotNull(live.currentLot());
        Long lotId = live.currentLot().id();
        Long playerId = live.currentLot().player().id();
        BigDecimal base = live.currentLot().basePrice();

        // Late joiner cannot enter already-started room
        assertThrows(ApiException.class, () -> roomService.joinRoom(code, extraEmail));

        // 6. Strict own-team-only bidding
        assertThrows(ApiException.class, () ->
            roomService.placeBid(code, new RoomDtos.RoomBidRequest(lotId, hostTeamId, base), friendEmail)
        );

        // Host bids for own team
        roomService.placeBid(code, new RoomDtos.RoomBidRequest(lotId, hostTeamId, base), hostEmail);
        // Friend outbids for own team
        BigDecimal winningBid = base.add(BigDecimal.valueOf(20));
        roomService.placeBid(code, new RoomDtos.RoomBidRequest(lotId, secondTeamId, winningBid), friendEmail);

        // Pause blocks bidding
        roomService.pauseRoom(code, hostEmail);
        assertThrows(ApiException.class, () ->
            roomService.placeBid(code, new RoomDtos.RoomBidRequest(lotId, hostTeamId, winningBid.add(BigDecimal.TEN)), hostEmail)
        );
        roomService.resumeRoom(code, hostEmail);

        // 7. Chat works & anti-spam rejects immediate second message
        RoomDtos.ChatMessageDto c1 = roomService.sendChat(code, "Nice bid!", hostEmail);
        assertEquals("Aswin Host", c1.senderName());
        assertThrows(ApiException.class, () -> roomService.sendChat(code, "spam!", hostEmail));

        // 8. Host declares SOLD -> friend's team strictly wins & purse deducted ONLY inside this room
        RoomDtos.RoomStateDto sold = roomService.declareSold(code, hostEmail);
        var res = sold.results().get(0);
        assertEquals(secondTeamId, res.winningTeamId());
        assertEquals(0, winningBid.compareTo(res.finalPrice()));

        // 9. Friend disconnects & reconnects -> team, purse & purchased player preserved
        roomService.leaveRoom(code, friendEmail);
        RoomDtos.RoomStateDto reconnected = roomService.reconnect(code, friendEmail);
        var friendParticipant = reconnected.participants().stream()
            .filter(p -> p.teamId().equals(secondTeamId)).findFirst().orElseThrow();
        assertTrue(friendParticipant.connected());

        var friendTeam = reconnected.teams().stream()
            .filter(t -> t.teamId().equals(secondTeamId)).findFirst().orElseThrow();
        assertEquals(0, BigDecimal.valueOf(400).subtract(winningBid).compareTo(friendTeam.remainingPurse()));
        assertTrue(friendTeam.players().stream().anyMatch(p -> p.playerId().equals(playerId)));

        // 10. End auction locks results
        RoomDtos.RoomStateDto ended = roomService.endRoom(code, hostEmail);
        assertEquals(GameRoom.RoomStatus.COMPLETED, ended.status());
        assertThrows(ApiException.class, () -> roomService.declareSold(code, hostEmail));
    }

    @Test
    void publicRoomShowsUpInPublicListing() {
        String hostEmail = ensureUser("Public Host", "pubhost.mp@test.local");
        RoomDtos.RoomStateDto pub = roomService.createRoom(new RoomDtos.CreateRoomRequest(
            "Open PKL Room",
            GameRoom.GameMode.PUBLIC_MULTIPLAYER,
            GameRoom.Privacy.PUBLIC,
            6,
            6,
            BigDecimal.valueOf(500),
            "Season 12 Baseline (₹5 Cr)",
            null,
            "Public Host",
            "STANDARD",
            BigDecimal.valueOf(5),
            40,
            15,
            "ALL",
            false,
            false,
            true
        ), hostEmail);

        assertTrue(roomService.listPublicRooms().stream().anyMatch(r -> r.roomCode().equals(pub.roomCode())));
    }
}

