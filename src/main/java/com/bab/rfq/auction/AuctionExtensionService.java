package com.bab.rfq.auction;

import com.bab.rfq.activity.ActivityLogService;
import com.bab.rfq.activity.EventType;
import com.bab.rfq.bid.Bid;
import com.bab.rfq.rfq.AuctionConfig;
import com.bab.rfq.rfq.Rfq;
import com.bab.rfq.rfq.TriggerType;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implements the British Auction extension rules from requirement §6:
 *
 *  - Trigger window = bidCloseAt - X minutes
 *  - Activity inside the window may extend bidCloseAt by Y minutes
 *  - newClose is hard-capped at forcedBidCloseAt (requirement §7)
 *
 * An RFQ may have one or more configured trigger types. The auction extends
 * if ANY of the configured triggers fires (logical OR).
 *
 * Called inline from BidService inside the same transaction as the bid insert,
 * so extensions are immediately durable and consistent with the bid that caused them.
 */
@Service
public class AuctionExtensionService {

    private final AuctionExtensionRepository extensions;
    private final ActivityLogService activity;

    public AuctionExtensionService(AuctionExtensionRepository extensions, ActivityLogService activity) {
        this.extensions = extensions;
        this.activity = activity;
    }

    /**
     * @param rankingBefore ordered supplier IDs (L1 first) before the new bid was inserted
     * @param rankingAfter  ordered supplier IDs (L1 first) after the new bid was inserted
     * @return true if bidCloseAt was advanced
     */
    public boolean evaluateAndApply(Rfq rfq, Bid newBid, List<Long> rankingBefore, List<Long> rankingAfter) {
        AuctionConfig cfg = rfq.getConfig();
        Instant now = Instant.now();
        Instant currentClose = rfq.getBidCloseAt();
        Instant windowStart = currentClose.minus(Duration.ofMinutes(cfg.getTriggerWindowMinutes()));

        if (now.isBefore(windowStart) || !now.isBefore(currentClose)) {
            return false;
        }

        Set<TriggerType> configured = cfg.getTriggerTypes();
        List<TriggerType> fired = new ArrayList<>();
        for (TriggerType type : configured) {
            if (predicate(type, rankingBefore, rankingAfter)) {
                fired.add(type);
            }
        }
        if (fired.isEmpty()) return false;

        Instant proposed = currentClose.plus(Duration.ofMinutes(cfg.getExtensionDurationMinutes()));
        Instant capped = proposed.isAfter(rfq.getForcedBidCloseAt()) ? rfq.getForcedBidCloseAt() : proposed;

        if (!capped.isAfter(currentClose)) {
            activity.log(rfq.getId(), EventType.EXTENSION_SKIPPED, newBid.getSupplierId(),
                    "Trigger fired (" + joinNames(fired) + ") but forced close already reached; no extension applied.");
            return false;
        }

        AuctionExtension ax = new AuctionExtension();
        ax.setRfqId(rfq.getId());
        ax.setTriggeredByBidId(newBid.getId());
        ax.setTriggerReason(joinNames(fired));
        ax.setExtendedFrom(currentClose);
        ax.setExtendedTo(capped);
        ax.setCreatedAt(now);
        extensions.save(ax);

        rfq.setBidCloseAt(capped);

        long minutes = Duration.between(currentClose, capped).toMinutes();
        String reasons = fired.stream().map(this::describeReason).collect(Collectors.joining("; "));
        activity.log(rfq.getId(), EventType.EXTENSION, newBid.getSupplierId(),
                "Auction extended by " + minutes + " min (reason: " + reasons + ").");
        return true;
    }

    private boolean predicate(TriggerType type, List<Long> before, List<Long> after) {
        return switch (type) {
            case BID_RECEIVED    -> true;
            case ANY_RANK_CHANGE -> !before.equals(after);
            case L1_RANK_CHANGE  -> l1Changed(before, after);
        };
    }

    private boolean l1Changed(List<Long> before, List<Long> after) {
        if (after.isEmpty()) return false;
        if (before.isEmpty()) return true;
        return !before.get(0).equals(after.get(0));
    }

    private String describeReason(TriggerType type) {
        return switch (type) {
            case BID_RECEIVED    -> "bid received in trigger window";
            case ANY_RANK_CHANGE -> "supplier ranking changed in trigger window";
            case L1_RANK_CHANGE  -> "lowest bidder (L1) changed in trigger window";
        };
    }

    private String joinNames(List<TriggerType> types) {
        return types.stream().map(Enum::name).collect(Collectors.joining(","));
    }
}
