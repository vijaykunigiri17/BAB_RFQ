package com.bab.rfq.bid;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ranking strategy: take the latest bid per supplier (max submittedAt),
 * sort ascending by totalAmount, ties broken by earliest submittedAt.
 * Position in the resulting list yields the rank label L1, L2, L3...
 */
@Service
public class RankingService {

    public List<Bid> latestBidPerSupplier(List<Bid> rfqBids) {
        Map<Long, Bid> latest = new HashMap<>();
        for (Bid b : rfqBids) {
            Bid current = latest.get(b.getSupplierId());
            if (current == null || b.getSubmittedAt().isAfter(current.getSubmittedAt())) {
                latest.put(b.getSupplierId(), b);
            }
        }
        List<Bid> sorted = new ArrayList<>(latest.values());
        sorted.sort(Comparator
                .comparing(Bid::getTotalAmount)
                .thenComparing(Bid::getSubmittedAt));
        return sorted;
    }

    /** Ordered list of supplier IDs by current rank (index 0 = L1). */
    public List<Long> rankedSupplierIds(List<Bid> rfqBids) {
        return latestBidPerSupplier(rfqBids).stream().map(Bid::getSupplierId).toList();
    }
}
