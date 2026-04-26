package com.bab.rfq.auction;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "auction_extensions")
public class AuctionExtension {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rfq_id", nullable = false)
    private Long rfqId;

    @Column(name = "triggered_by_bid_id")
    private Long triggeredByBidId;

    @Column(name = "trigger_reason", nullable = false, length = 64)
    private String triggerReason;

    @Column(name = "extended_from", nullable = false)
    private Instant extendedFrom;

    @Column(name = "extended_to", nullable = false)
    private Instant extendedTo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRfqId() { return rfqId; }
    public void setRfqId(Long rfqId) { this.rfqId = rfqId; }
    public Long getTriggeredByBidId() { return triggeredByBidId; }
    public void setTriggeredByBidId(Long v) { this.triggeredByBidId = v; }
    public String getTriggerReason() { return triggerReason; }
    public void setTriggerReason(String v) { this.triggerReason = v; }
    public Instant getExtendedFrom() { return extendedFrom; }
    public void setExtendedFrom(Instant v) { this.extendedFrom = v; }
    public Instant getExtendedTo() { return extendedTo; }
    public void setExtendedTo(Instant v) { this.extendedTo = v; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant v) { this.createdAt = v; }
}
