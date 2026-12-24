package com.pklauction.repository;

import com.pklauction.domain.AuctionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuctionResultRepository extends JpaRepository<AuctionResult, Long> {
    List<AuctionResult> findByAuctionIdOrderByDecidedAtDesc(Long auctionId);
    List<AuctionResult> findAllByOrderByDecidedAtDesc();
}

