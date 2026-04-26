package com.bab.rfq.bid;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bids")
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rfq_id", nullable = false)
    private Long rfqId;

    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Column(name = "carrier_name", nullable = false, length = 160)
    private String carrierName;

    @Column(name = "freight_charges", nullable = false, precision = 14, scale = 2)
    private BigDecimal freightCharges;

    @Column(name = "origin_charges", nullable = false, precision = 14, scale = 2)
    private BigDecimal originCharges;

    @Column(name = "destination_charges", nullable = false, precision = 14, scale = 2)
    private BigDecimal destinationCharges;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "transit_time_hours", nullable = false)
    private int transitTimeHours;

    @Column(name = "quote_validity_until", nullable = false)
    private Instant quoteValidityUntil;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRfqId() { return rfqId; }
    public void setRfqId(Long rfqId) { this.rfqId = rfqId; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public String getCarrierName() { return carrierName; }
    public void setCarrierName(String carrierName) { this.carrierName = carrierName; }
    public BigDecimal getFreightCharges() { return freightCharges; }
    public void setFreightCharges(BigDecimal v) { this.freightCharges = v; }
    public BigDecimal getOriginCharges() { return originCharges; }
    public void setOriginCharges(BigDecimal v) { this.originCharges = v; }
    public BigDecimal getDestinationCharges() { return destinationCharges; }
    public void setDestinationCharges(BigDecimal v) { this.destinationCharges = v; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal v) { this.totalAmount = v; }
    public int getTransitTimeHours() { return transitTimeHours; }
    public void setTransitTimeHours(int v) { this.transitTimeHours = v; }
    public Instant getQuoteValidityUntil() { return quoteValidityUntil; }
    public void setQuoteValidityUntil(Instant v) { this.quoteValidityUntil = v; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant v) { this.submittedAt = v; }
}
