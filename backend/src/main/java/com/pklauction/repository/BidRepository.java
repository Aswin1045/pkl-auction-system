package com.pklauction.repository;

import com.pklauction.domain.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {
    List<Bid> findByAuctionPlayerIdOrderByPlacedAtDesc(Long auctionPlayerId);
    List<Bid> findTop25ByAuctionIdOrderByPlacedAtDesc(Long auctionId);
}

