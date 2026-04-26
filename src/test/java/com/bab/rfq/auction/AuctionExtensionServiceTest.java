package com.bab.rfq.auction;

import com.bab.rfq.activity.ActivityLogService;
import com.bab.rfq.bid.Bid;
import com.bab.rfq.rfq.AuctionConfig;
import com.bab.rfq.rfq.Rfq;
import com.bab.rfq.rfq.RfqStatus;
import com.bab.rfq.rfq.TriggerType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuctionExtensionServiceTest {

    private AuctionExtensionRepository extensionRepo;
    private ActivityLogService activity;
    private AuctionExtensionService service;

    @BeforeEach
    void setUp() {
        extensionRepo = mock(AuctionExtensionRepository.class);
        activity = mock(ActivityLogService.class);
        service = new AuctionExtensionService(extensionRepo, activity);
        when(extensionRepo.save(any(AuctionExtension.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Rfq rfqWith(Set<TriggerType> types, int xMin, int yMin, Instant close, Instant forced) {
        Rfq r = new Rfq();
        r.setId(1L);
        r.setStatus(RfqStatus.ACTIVE);
        r.setBidCloseAt(close);
        r.setForcedBidCloseAt(forced);
        AuctionConfig cfg = new AuctionConfig();
        cfg.setTriggerWindowMinutes(xMin);
        cfg.setExtensionDurationMinutes(yMin);
        cfg.setTriggerTypes(EnumSet.copyOf(types));
        cfg.setRfq(r);
        r.setConfig(cfg);
        return r;
    }

    private Bid newBid(long supplierId) {
        Bid b = new Bid();
        b.setId(100L);
        b.setSupplierId(supplierId);
        b.setTotalAmount(BigDecimal.valueOf(500));
        b.setSubmittedAt(Instant.now());
        return b;
    }

    @Test
    void bidReceivedInWindow_extends() {
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(2));     // inside 10-min window
        Instant forced = now.plus(Duration.ofMinutes(60));
        Rfq rfq = rfqWith(EnumSet.of(TriggerType.BID_RECEIVED), 10, 5, close, forced);

        boolean extended = service.evaluateAndApply(rfq, newBid(1L), List.of(), List.of(1L));

        assertThat(extended).isTrue();
        assertThat(rfq.getBidCloseAt()).isEqualTo(close.plus(Duration.ofMinutes(5)));
        verify(extensionRepo).save(any(AuctionExtension.class));
    }

    @Test
    void bidOutsideWindow_doesNotExtend() {
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(30));    // outside 10-min window
        Instant forced = now.plus(Duration.ofMinutes(60));
        Rfq rfq = rfqWith(EnumSet.of(TriggerType.BID_RECEIVED), 10, 5, close, forced);

        boolean extended = service.evaluateAndApply(rfq, newBid(1L), List.of(), List.of(1L));

        assertThat(extended).isFalse();
        assertThat(rfq.getBidCloseAt()).isEqualTo(close);
        verifyNoInteractions(extensionRepo);
    }

    @Test
    void l1Trigger_doesNotExtendOnNonLeaderReorder() {
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(2));
        Instant forced = now.plus(Duration.ofMinutes(60));
        Rfq rfq = rfqWith(EnumSet.of(TriggerType.L1_RANK_CHANGE), 10, 5, close, forced);

        boolean extended = service.evaluateAndApply(rfq, newBid(3L),
                List.of(1L, 2L, 3L),
                List.of(1L, 3L, 2L));

        assertThat(extended).isFalse();
    }

    @Test
    void l1Trigger_extendsWhenLeaderChanges() {
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(2));
        Instant forced = now.plus(Duration.ofMinutes(60));
        Rfq rfq = rfqWith(EnumSet.of(TriggerType.L1_RANK_CHANGE), 10, 5, close, forced);

        boolean extended = service.evaluateAndApply(rfq, newBid(3L),
                List.of(1L, 2L, 3L),
                List.of(3L, 1L, 2L));

        assertThat(extended).isTrue();
    }

    @Test
    void extensionNeverExceedsForcedClose() {
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(2));     // close in 2 min
        Instant forced = now.plus(Duration.ofMinutes(4));    // forced in 4 min, Y=5 would push beyond
        Rfq rfq = rfqWith(EnumSet.of(TriggerType.BID_RECEIVED), 10, 5, close, forced);

        boolean extended = service.evaluateAndApply(rfq, newBid(1L), List.of(), List.of(1L));

        assertThat(extended).isTrue();
        assertThat(rfq.getBidCloseAt()).isEqualTo(forced);
    }

    @Test
    void extensionAtForcedClose_isNoOp() {
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(2));
        // forced equals close — extension would have nowhere to go
        Rfq rfq = rfqWith(EnumSet.of(TriggerType.BID_RECEIVED), 10, 5, close, close);

        boolean extended = service.evaluateAndApply(rfq, newBid(1L), List.of(), List.of(1L));

        assertThat(extended).isFalse();
        assertThat(rfq.getBidCloseAt()).isEqualTo(close);
    }

    @Test
    void multipleTriggersOR_extendsIfAnyFires() {
        // Selected: ANY_RANK_CHANGE + L1_RANK_CHANGE
        // Bid causes a non-L1 reorder — ANY fires, L1 does not. With OR semantics, should extend.
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(2));
        Instant forced = now.plus(Duration.ofMinutes(60));
        Rfq rfq = rfqWith(
                EnumSet.of(TriggerType.ANY_RANK_CHANGE, TriggerType.L1_RANK_CHANGE),
                10, 5, close, forced);

        boolean extended = service.evaluateAndApply(rfq, newBid(3L),
                List.of(1L, 2L, 3L),
                List.of(1L, 3L, 2L));

        assertThat(extended).isTrue();
    }

    @Test
    void multipleTriggers_doNotFire_doesNotExtend() {
        // Selected: ANY_RANK_CHANGE + L1_RANK_CHANGE (no BID_RECEIVED).
        // Ranking unchanged before/after — neither predicate fires.
        Instant now = Instant.now();
        Instant close = now.plus(Duration.ofMinutes(2));
        Instant forced = now.plus(Duration.ofMinutes(60));
        Rfq rfq = rfqWith(
                EnumSet.of(TriggerType.ANY_RANK_CHANGE, TriggerType.L1_RANK_CHANGE),
                10, 5, close, forced);

        boolean extended = service.evaluateAndApply(rfq, newBid(2L),
                List.of(1L, 2L, 3L),
                List.of(1L, 2L, 3L));

        assertThat(extended).isFalse();
    }
}
