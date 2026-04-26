package com.bab.rfq.bid;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findByRfqIdOrderBySubmittedAtAsc(Long rfqId);

    long countByRfqId(Long rfqId);
}
