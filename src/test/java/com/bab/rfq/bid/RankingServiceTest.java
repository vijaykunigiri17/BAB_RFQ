package com.bab.rfq.bid;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RankingServiceTest {

    private final RankingService ranking = new RankingService();

    private Bid bid(long supplier, double total, Instant t) {
        Bid b = new Bid();
        b.setSupplierId(supplier);
        b.setTotalAmount(BigDecimal.valueOf(total));
        b.setSubmittedAt(t);
        return b;
    }

    @Test
    void latestBidPerSupplier_isUsedForRanking() {
        Instant t = Instant.parse("2025-01-01T10:00:00Z");
        // Supplier 1: first bid 500, then 300 (current)
        // Supplier 2: 400
        // Supplier 3: 350
        List<Bid> all = List.of(
                bid(1L, 500, t),
                bid(2L, 400, t.plusSeconds(60)),
                bid(3L, 350, t.plusSeconds(120)),
                bid(1L, 300, t.plusSeconds(180))
        );

        List<Long> ranks = ranking.rankedSupplierIds(all);

        // Lowest current totals: 1L (300), 3L (350), 2L (400)
        assertThat(ranks).containsExactly(1L, 3L, 2L);
    }

    @Test
    void tieBreakBySubmittedAt() {
        Instant t = Instant.parse("2025-01-01T10:00:00Z");
        List<Bid> all = List.of(
                bid(1L, 400, t.plusSeconds(60)),
                bid(2L, 400, t)                 // earlier — wins tie
        );

        assertThat(ranking.rankedSupplierIds(all)).containsExactly(2L, 1L);
    }
}
