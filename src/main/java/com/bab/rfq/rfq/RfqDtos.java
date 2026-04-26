package com.bab.rfq.rfq;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class RfqDtos {

    public record AuctionConfigPayload(
            @Min(1) int triggerWindowMinutes,
            @Min(1) int extensionDurationMinutes,
            @NotNull @NotEmpty Set<TriggerType> triggerTypes
    ) {}

    public record CreateRfqRequest(
            @NotBlank @Size(max = 64) String referenceId,
            @NotBlank @Size(max = 255) String name,
            @NotNull @Future Instant bidStartAt,
            @NotNull @Future Instant bidCloseAt,
            @NotNull @Future Instant forcedBidCloseAt,
            LocalDate pickupDate,
            @NotNull @Valid AuctionConfigPayload auctionConfig
    ) {}

    public record RfqSummary(
            Long id,
            String referenceId,
            String name,
            String buyerName,
            RfqStatus status,
            Instant bidStartAt,
            Instant bidCloseAt,
            Instant forcedBidCloseAt,
            BigDecimal currentLowestBid,
            String currentLowestSupplier,
            int totalBids
    ) {}

    public record AuctionConfigView(
            int triggerWindowMinutes,
            int extensionDurationMinutes,
            Set<TriggerType> triggerTypes
    ) {}

    public record RankedBidView(
            Long bidId,
            int rank,
            Long supplierId,
            String supplierName,
            String carrierName,
            BigDecimal freightCharges,
            BigDecimal originCharges,
            BigDecimal destinationCharges,
            BigDecimal totalAmount,
            int transitTimeHours,
            Instant quoteValidityUntil,
            Instant submittedAt
    ) {}

    public record ActivityLogView(
            Long id,
            String eventType,
            String description,
            String actorName,
            Instant createdAt
    ) {}

    public record RfqDetails(
            Long id,
            String referenceId,
            String name,
            String buyerName,
            RfqStatus status,
            Instant bidStartAt,
            Instant bidCloseAt,
            Instant originalBidCloseAt,
            Instant forcedBidCloseAt,
            LocalDate pickupDate,
            AuctionConfigView auctionConfig,
            List<RankedBidView> rankedBids,
            List<ActivityLogView> activity,
            int totalExtensions
    ) {}

    private RfqDtos() {}
}
