package com.bab.rfq.rfq;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "rfqs")
public class Rfq {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_id", nullable = false, unique = true, length = 64)
    private String referenceId;

    @Column(nullable = false)
    private String name;

    @Column(name = "buyer_id", nullable = false)
    private Long buyerId;

    @Column(name = "bid_start_at", nullable = false)
    private Instant bidStartAt;

    @Column(name = "bid_close_at", nullable = false)
    private Instant bidCloseAt;

    @Column(name = "original_bid_close_at", nullable = false)
    private Instant originalBidCloseAt;

    @Column(name = "forced_bid_close_at", nullable = false)
    private Instant forcedBidCloseAt;

    @Column(name = "pickup_date")
    private LocalDate pickupDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RfqStatus status;

    @Column(name = "british_auction_enabled", nullable = false)
    private boolean britishAuctionEnabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToOne(mappedBy = "rfq", cascade = CascadeType.ALL, fetch = FetchType.LAZY, optional = false)
    private AuctionConfig config;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Long getBuyerId() { return buyerId; }
    public void setBuyerId(Long buyerId) { this.buyerId = buyerId; }
    public Instant getBidStartAt() { return bidStartAt; }
    public void setBidStartAt(Instant bidStartAt) { this.bidStartAt = bidStartAt; }
    public Instant getBidCloseAt() { return bidCloseAt; }
    public void setBidCloseAt(Instant bidCloseAt) { this.bidCloseAt = bidCloseAt; }
    public Instant getOriginalBidCloseAt() { return originalBidCloseAt; }
    public void setOriginalBidCloseAt(Instant originalBidCloseAt) { this.originalBidCloseAt = originalBidCloseAt; }
    public Instant getForcedBidCloseAt() { return forcedBidCloseAt; }
    public void setForcedBidCloseAt(Instant forcedBidCloseAt) { this.forcedBidCloseAt = forcedBidCloseAt; }
    public LocalDate getPickupDate() { return pickupDate; }
    public void setPickupDate(LocalDate pickupDate) { this.pickupDate = pickupDate; }
    public RfqStatus getStatus() { return status; }
    public void setStatus(RfqStatus status) { this.status = status; }
    public boolean isBritishAuctionEnabled() { return britishAuctionEnabled; }
    public void setBritishAuctionEnabled(boolean v) { this.britishAuctionEnabled = v; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public AuctionConfig getConfig() { return config; }
    public void setConfig(AuctionConfig config) { this.config = config; }
}
