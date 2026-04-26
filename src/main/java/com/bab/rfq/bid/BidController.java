package com.bab.rfq.bid;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rfqs/{rfqId}/bids")
public class BidController {

    private final BidService bidService;

    public BidController(BidService bidService) {
        this.bidService = bidService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPPLIER')")
    public BidDtos.SubmitBidResponse submit(@PathVariable Long rfqId,
                                            @Valid @RequestBody BidDtos.SubmitBidRequest req) {
        return bidService.submit(rfqId, req);
    }
}
