package com.bab.rfq.auction;

import com.bab.rfq.activity.ActivityLogService;
import com.bab.rfq.activity.EventType;
import com.bab.rfq.rfq.Rfq;
import com.bab.rfq.rfq.RfqRepository;
import com.bab.rfq.rfq.RfqStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Periodic safety job that complements the inline extension logic in BidService.
 * Responsibilities:
 *   1. Activate DRAFT RFQs whose bidStartAt has passed.
 *   2. Naturally close ACTIVE RFQs whose (possibly-extended) bidCloseAt has passed.
 *   3. Force-close any RFQ whose forcedBidCloseAt has passed.
 */
@Component
@Profile("!test")
public class AuctionLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(AuctionLifecycleScheduler.class);

    private final RfqRepository rfqs;
    private final ActivityLogService activity;

    public AuctionLifecycleScheduler(RfqRepository rfqs, ActivityLogService activity) {
        this.rfqs = rfqs;
        this.activity = activity;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.lifecycle-ms:15000}", initialDelay = 5000)
    @Transactional
    public void tick() {
        Instant now = Instant.now();

        // 1. Activate
        List<Rfq> toActivate = rfqs.findReadyToActivate(RfqStatus.DRAFT, now);
        for (Rfq r : toActivate) {
            r.setStatus(RfqStatus.ACTIVE);
            activity.log(r.getId(), EventType.ACTIVATED, null,
                    "Auction activated (bidStartAt reached).");
        }

        // 2. Force close (must come before natural close — wins ties)
        List<Rfq> toForce = rfqs.findReadyToForceClose(
                List.of(RfqStatus.ACTIVE, RfqStatus.DRAFT), now);
        for (Rfq r : toForce) {
            r.setStatus(RfqStatus.FORCE_CLOSED);
            activity.log(r.getId(), EventType.FORCE_CLOSED, null,
                    "Auction force-closed (forcedBidCloseAt reached).");
        }

        // 3. Natural close
        List<Rfq> toClose = rfqs.findReadyToClose(RfqStatus.ACTIVE, now);
        for (Rfq r : toClose) {
            // skip if it was just force-closed in this same tick
            if (r.getStatus() != RfqStatus.ACTIVE) continue;
            r.setStatus(RfqStatus.CLOSED);
            activity.log(r.getId(), EventType.CLOSED, null,
                    "Auction closed (bidCloseAt reached).");
        }

        if (!toActivate.isEmpty() || !toClose.isEmpty() || !toForce.isEmpty()) {
            log.info("Lifecycle tick: activated={}, closed={}, forceClosed={}",
                    toActivate.size(), toClose.size(), toForce.size());
        }
    }
}
