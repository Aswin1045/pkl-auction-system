package com.pklauction.service;

import com.pklauction.domain.Auction;
import com.pklauction.domain.AuctionPlayer;
import com.pklauction.domain.Enums;
import com.pklauction.domain.GameRoom;
import com.pklauction.repository.AuctionPlayerRepository;
import com.pklauction.repository.GameRoomRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class AuctionTimerScheduler {

    private static final Logger log = LoggerFactory.getLogger(AuctionTimerScheduler.class);

    private final AuctionPlayerRepository auctionPlayerRepo;
    private final GameRoomRepository roomRepo;
    private final AuctionService auctionService;
    private final RoomService roomService;

    public AuctionTimerScheduler(
        AuctionPlayerRepository auctionPlayerRepo,
        GameRoomRepository roomRepo,
        AuctionService auctionService,
        RoomService roomService
    ) {
        this.auctionPlayerRepo = auctionPlayerRepo;
        this.roomRepo = roomRepo;
        this.auctionService = auctionService;
        this.roomService = roomService;
    }

    @Scheduled(fixedRate = 1000, initialDelay = 5000)
    public void closeExpiredLots() {
        List<AuctionPlayer> expired = auctionPlayerRepo
            .findExpiredLiveLots(Enums.LotStatus.LIVE, Instant.now());

        for (AuctionPlayer lot : expired) {
            try {
                Auction auction = lot.getAuction();
                if (auction == null || auction.getStatus() != Enums.AuctionStatus.LIVE) {
                    continue;
                }
                Optional<GameRoom> roomOpt = roomRepo.findByAuctionId(auction.getId());
                if (roomOpt.isPresent()) {
                    GameRoom room = roomOpt.get();
                    if (room.getStatus() == GameRoom.RoomStatus.LIVE) {
                        log.info("Auto-closing expired room lot {} in room {}", lot.getId(), room.getRoomCode());
                        roomService.autoCloseExpiredLot(room.getRoomCode(), lot.getId());
                    }
                } else {
                    log.info("Auto-closing expired auction lot {} in auction {}", lot.getId(), auction.getId());
                    auctionService.autoCloseExpiredLot(auction.getId(), lot.getId());
                }
            } catch (Exception ex) {
                log.warn("Failed auto-closing expired lot {}: {}", lot.getId(), ex.getMessage());
            }
        }
    }
}
