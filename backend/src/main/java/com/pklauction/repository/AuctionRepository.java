package com.pklauction.repository;

import com.pklauction.domain.Auction;
import com.pklauction.domain.Enums;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuctionRepository extends JpaRepository<Auction, Long> {
    List<Auction> findAllByOrderByCreatedAtDesc();
    List<Auction> findByStatus(Enums.AuctionStatus status);
}

