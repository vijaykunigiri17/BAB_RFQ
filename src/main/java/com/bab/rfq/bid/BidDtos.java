package com.bab.rfq.bid;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public class BidDtos {

    public record SubmitBidRequest(
            @NotBlank @Size(max = 160) String carrierName,
            @NotNull @DecimalMin("0.00") BigDecimal freightCharges,
            @NotNull @DecimalMin("0.00") BigDecimal originCharges,
            @NotNull @DecimalMin("0.00") BigDecimal destinationCharges,
            @Min(1) int transitTimeHours,
            @NotNull @Future Instant quoteValidityUntil
    ) {}

    public record SubmitBidResponse(
            Long bidId,
            BigDecimal totalAmount,
            int rank,
            boolean auctionExtended,
            Instant newBidCloseAt
    ) {}

    private BidDtos() {}
}
