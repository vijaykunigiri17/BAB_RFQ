package com.bab.rfq.bid;

import com.bab.rfq.activity.ActivityLogService;
import com.bab.rfq.activity.EventType;
import com.bab.rfq.auction.AuctionExtensionService;
import com.bab.rfq.auth.AuthPrincipal;
import com.bab.rfq.common.ApiException;
import com.bab.rfq.common.SecurityUtils;
import com.bab.rfq.rfq.Rfq;
import com.bab.rfq.rfq.RfqRepository;
import com.bab.rfq.rfq.RfqStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class BidService {

    private final BidRepository bids;
    private final RfqRepository rfqs;
    private final RankingService ranking;
    private final AuctionExtensionService extensions;
    private final ActivityLogService activity;

    public BidService(BidRepository bids,
                      RfqRepository rfqs,
                      RankingService ranking,
                      AuctionExtensionService extensions,
                      ActivityLogService activity) {
        this.bids = bids;
        this.rfqs = rfqs;
        this.ranking = ranking;
        this.extensions = extensions;
        this.activity = activity;
    }

    @Transactional
    public BidDtos.SubmitBidResponse submit(Long rfqId, BidDtos.SubmitBidRequest req) {
        AuthPrincipal me = SecurityUtils.currentPrincipal();

        Rfq rfq = rfqs.findById(rfqId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RFQ not found"));

        Instant now = Instant.now();
        if (rfq.getStatus() != RfqStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction is not active (status=" + rfq.getStatus() + ")");
        }
        if (!now.isBefore(rfq.getBidCloseAt())) {
            throw new ApiException(HttpStatus.CONFLICT, "Bid close time has passed");
        }

        List<Bid> existing = bids.findByRfqIdOrderBySubmittedAtAsc(rfqId);
        List<Long> rankingBefore = ranking.rankedSupplierIds(existing);

        BigDecimal total = req.freightCharges()
                .add(req.originCharges())
                .add(req.destinationCharges());

        Bid bid = new Bid();
        bid.setRfqId(rfqId);
        bid.setSupplierId(me.userId());
        bid.setCarrierName(req.carrierName());
        bid.setFreightCharges(req.freightCharges());
        bid.setOriginCharges(req.originCharges());
        bid.setDestinationCharges(req.destinationCharges());
        bid.setTotalAmount(total);
        bid.setTransitTimeHours(req.transitTimeHours());
        bid.setQuoteValidityUntil(req.quoteValidityUntil());
        bid.setSubmittedAt(now);
        bids.save(bid);

        List<Bid> after = bids.findByRfqIdOrderBySubmittedAtAsc(rfqId);
        List<Long> rankingAfter = ranking.rankedSupplierIds(after);
        int rank = rankingAfter.indexOf(me.userId()) + 1;

        activity.log(rfqId, EventType.BID_SUBMITTED, me.userId(),
                "Bid submitted: " + req.carrierName() + " — total " + total + " (rank L" + rank + ")");

        boolean extended = extensions.evaluateAndApply(rfq, bid, rankingBefore, rankingAfter);

        return new BidDtos.SubmitBidResponse(
                bid.getId(),
                total,
                rank,
                extended,
                rfq.getBidCloseAt()
        );
    }
}
