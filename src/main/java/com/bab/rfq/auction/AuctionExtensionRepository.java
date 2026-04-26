package com.bab.rfq.auction;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuctionExtensionRepository extends JpaRepository<AuctionExtension, Long> {
    long countByRfqId(Long rfqId);
}
