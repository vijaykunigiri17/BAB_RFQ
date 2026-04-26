package com.bab.rfq.rfq;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface RfqRepository extends JpaRepository<Rfq, Long> {

    List<Rfq> findAllByOrderByCreatedAtDesc();

    List<Rfq> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);

    @Query("select r from Rfq r where r.status = :status and r.bidStartAt <= :now")
    List<Rfq> findReadyToActivate(RfqStatus status, Instant now);

    @Query("select r from Rfq r where r.status = :status and r.bidCloseAt <= :now")
    List<Rfq> findReadyToClose(RfqStatus status, Instant now);

    @Query("select r from Rfq r where r.status in :statuses and r.forcedBidCloseAt <= :now")
    List<Rfq> findReadyToForceClose(List<RfqStatus> statuses, Instant now);
}
