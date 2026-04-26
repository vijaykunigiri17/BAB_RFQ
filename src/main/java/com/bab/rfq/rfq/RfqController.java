package com.bab.rfq.rfq;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rfqs")
public class RfqController {

    private final RfqService rfqService;

    public RfqController(RfqService rfqService) {
        this.rfqService = rfqService;
    }

    @PostMapping
    @PreAuthorize("hasRole('BUYER')")
    public RfqDtos.RfqDetails create(@Valid @RequestBody RfqDtos.CreateRfqRequest req) {
        return rfqService.create(req);
    }

    @GetMapping
    public List<RfqDtos.RfqSummary> list() {
        return rfqService.list();
    }

    @GetMapping("/{id}")
    public RfqDtos.RfqDetails details(@PathVariable Long id) {
        return rfqService.getDetails(id);
    }

    @GetMapping("/{id}/details")
    public RfqDtos.RfqDetails detailsAlias(@PathVariable Long id) {
        return rfqService.getDetails(id);
    }
}
