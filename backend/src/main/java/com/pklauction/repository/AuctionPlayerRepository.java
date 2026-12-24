package com.pklauction.repository;

import com.pklauction.domain.AuctionPlayer;
import com.pklauction.domain.Enums;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AuctionPlayerRepository extends JpaRepository<AuctionPlayer, Long> {
    List<AuctionPlayer> findByAuctionIdOrderByLotOrderAsc(Long auctionId);
    Optional<AuctionPlayer> findByAuctionIdAndStatus(Long auctionId, Enums.LotStatus status);
    Optional<AuctionPlayer> findFirstByAuctionIdAndStatusOrderByLotOrderAsc(Long auctionId, Enums.LotStatus status);
    Optional<AuctionPlayer> findByAuctionIdAndPlayerId(Long auctionId, Long playerId);
    @Query("SELECT ap FROM AuctionPlayer ap JOIN FETCH ap.auction WHERE ap.status = :status AND ap.lotEndsAt IS NOT NULL AND ap.lotEndsAt < :now")
    List<AuctionPlayer> findExpiredLiveLots(@Param("status") Enums.LotStatus status, @Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ap FROM AuctionPlayer ap WHERE ap.id = :id")
    Optional<AuctionPlayer> findByIdForUpdate(@Param("id") Long id);
}

