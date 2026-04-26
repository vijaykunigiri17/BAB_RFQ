package com.bab.rfq.rfq;

import com.bab.rfq.activity.ActivityLog;
import com.bab.rfq.activity.ActivityLogRepository;
import com.bab.rfq.activity.ActivityLogService;
import com.bab.rfq.activity.EventType;
import com.bab.rfq.auction.AuctionExtensionRepository;
import com.bab.rfq.auth.AuthPrincipal;
import com.bab.rfq.auth.User;
import com.bab.rfq.auth.UserRepository;
import com.bab.rfq.bid.Bid;
import com.bab.rfq.bid.BidRepository;
import com.bab.rfq.bid.RankingService;
import com.bab.rfq.common.ApiException;
import com.bab.rfq.common.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RfqService {

    private final RfqRepository rfqs;
    private final UserRepository users;
    private final BidRepository bids;
    private final ActivityLogRepository activityRepo;
    private final ActivityLogService activity;
    private final AuctionExtensionRepository extensions;
    private final RankingService ranking;

    public RfqService(RfqRepository rfqs,
                      UserRepository users,
                      BidRepository bids,
                      ActivityLogRepository activityRepo,
                      ActivityLogService activity,
                      AuctionExtensionRepository extensions,
                      RankingService ranking) {
        this.rfqs = rfqs;
        this.users = users;
        this.bids = bids;
        this.activityRepo = activityRepo;
        this.activity = activity;
        this.extensions = extensions;
        this.ranking = ranking;
    }

    @Transactional
    public RfqDtos.RfqDetails create(RfqDtos.CreateRfqRequest req) {
        AuthPrincipal me = SecurityUtils.currentPrincipal();

        if (!req.bidCloseAt().isAfter(req.bidStartAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "bidCloseAt must be after bidStartAt");
        }
        if (!req.forcedBidCloseAt().isAfter(req.bidCloseAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "forcedBidCloseAt must be after bidCloseAt");
        }

        Rfq rfq = new Rfq();
        rfq.setReferenceId(req.referenceId());
        rfq.setName(req.name());
        rfq.setBuyerId(me.userId());
        rfq.setBidStartAt(req.bidStartAt());
        rfq.setBidCloseAt(req.bidCloseAt());
        rfq.setOriginalBidCloseAt(req.bidCloseAt());
        rfq.setForcedBidCloseAt(req.forcedBidCloseAt());
        rfq.setPickupDate(req.pickupDate());
        rfq.setStatus(RfqStatus.DRAFT);
        rfq.setBritishAuctionEnabled(true);
        rfq.setCreatedAt(Instant.now());

        AuctionConfig cfg = new AuctionConfig();
        cfg.setRfq(rfq);
        cfg.setTriggerWindowMinutes(req.auctionConfig().triggerWindowMinutes());
        cfg.setExtensionDurationMinutes(req.auctionConfig().extensionDurationMinutes());
        cfg.setTriggerTypes(java.util.EnumSet.copyOf(req.auctionConfig().triggerTypes()));
        rfq.setConfig(cfg);

        rfqs.save(rfq);

        String triggerList = cfg.getTriggerTypes().stream()
                .map(Enum::name)
                .sorted()
                .collect(java.util.stream.Collectors.joining(","));
        activity.log(rfq.getId(), EventType.RFQ_CREATED, me.userId(),
                "RFQ created with British Auction (X=" + cfg.getTriggerWindowMinutes()
                        + "m, Y=" + cfg.getExtensionDurationMinutes()
                        + "m, triggers=[" + triggerList + "])");

        return getDetails(rfq.getId());
    }

    @Transactional(readOnly = true)
    public List<RfqDtos.RfqSummary> list() {
        List<Rfq> all = rfqs.findAllByOrderByCreatedAtDesc();
        Map<Long, String> buyerNames = buyerNameMap(all);
        return all.stream().map(r -> toSummary(r, buyerNames)).toList();
    }

    @Transactional(readOnly = true)
    public RfqDtos.RfqDetails getDetails(Long rfqId) {
        Rfq rfq = rfqs.findById(rfqId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RFQ not found"));

        List<Bid> rfqBids = bids.findByRfqIdOrderBySubmittedAtAsc(rfqId);
        List<Bid> ranked = ranking.latestBidPerSupplier(rfqBids);

        Map<Long, String> supplierNames = userNameMap(ranked.stream().map(Bid::getSupplierId).toList());
        List<RfqDtos.RankedBidView> rankedViews = new java.util.ArrayList<>(ranked.size());
        for (int i = 0; i < ranked.size(); i++) {
            Bid b = ranked.get(i);
            rankedViews.add(new RfqDtos.RankedBidView(
                    b.getId(),
                    i + 1,
                    b.getSupplierId(),
                    supplierNames.getOrDefault(b.getSupplierId(), "Supplier #" + b.getSupplierId()),
                    b.getCarrierName(),
                    b.getFreightCharges(),
                    b.getOriginCharges(),
                    b.getDestinationCharges(),
                    b.getTotalAmount(),
                    b.getTransitTimeHours(),
                    b.getQuoteValidityUntil(),
                    b.getSubmittedAt()
            ));
        }

        List<ActivityLog> logs = activityRepo.findByRfqIdOrderByCreatedAtDesc(rfqId);
        Map<Long, String> actorNames = userNameMap(
                logs.stream().map(ActivityLog::getActorUserId).filter(java.util.Objects::nonNull).toList());
        List<RfqDtos.ActivityLogView> activityViews = logs.stream().map(l -> new RfqDtos.ActivityLogView(
                l.getId(),
                l.getEventType().name(),
                l.getDescription(),
                l.getActorUserId() == null ? null : actorNames.getOrDefault(l.getActorUserId(), "User #" + l.getActorUserId()),
                l.getCreatedAt()
        )).toList();

        AuctionConfig cfg = rfq.getConfig();
        RfqDtos.AuctionConfigView cfgView = new RfqDtos.AuctionConfigView(
                cfg.getTriggerWindowMinutes(),
                cfg.getExtensionDurationMinutes(),
                java.util.Set.copyOf(cfg.getTriggerTypes())
        );

        String buyerName = users.findById(rfq.getBuyerId()).map(User::getName).orElse("Unknown");

        return new RfqDtos.RfqDetails(
                rfq.getId(),
                rfq.getReferenceId(),
                rfq.getName(),
                buyerName,
                rfq.getStatus(),
                rfq.getBidStartAt(),
                rfq.getBidCloseAt(),
                rfq.getOriginalBidCloseAt(),
                rfq.getForcedBidCloseAt(),
                rfq.getPickupDate(),
                cfgView,
                rankedViews,
                activityViews,
                (int) extensions.countByRfqId(rfqId)
        );
    }

    private RfqDtos.RfqSummary toSummary(Rfq r, Map<Long, String> buyerNames) {
        List<Bid> rfqBids = bids.findByRfqIdOrderBySubmittedAtAsc(r.getId());
        List<Bid> ranked = ranking.latestBidPerSupplier(rfqBids);
        BigDecimal lowest = ranked.isEmpty() ? null : ranked.get(0).getTotalAmount();
        String lowestSupplier = null;
        if (!ranked.isEmpty()) {
            lowestSupplier = users.findById(ranked.get(0).getSupplierId()).map(User::getName).orElse(null);
        }
        return new RfqDtos.RfqSummary(
                r.getId(),
                r.getReferenceId(),
                r.getName(),
                buyerNames.getOrDefault(r.getBuyerId(), "Unknown"),
                r.getStatus(),
                r.getBidStartAt(),
                r.getBidCloseAt(),
                r.getForcedBidCloseAt(),
                lowest,
                lowestSupplier,
                rfqBids.size()
        );
    }

    private Map<Long, String> buyerNameMap(List<Rfq> rfqList) {
        return userNameMap(rfqList.stream().map(Rfq::getBuyerId).toList());
    }

    private Map<Long, String> userNameMap(List<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<Long, String> map = new HashMap<>();
        users.findAllById(ids).forEach(u -> map.put(u.getId(), u.getName()));
        return map;
    }
}
