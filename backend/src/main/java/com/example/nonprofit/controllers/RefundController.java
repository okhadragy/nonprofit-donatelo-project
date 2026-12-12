package com.example.nonprofit.controllers;

import com.example.nonprofit.dto.RefundConfirmationRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.services.RefundService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/refunds")
public class RefundController {
    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @GetMapping
    public List<TransactionResponse> getAllRefunds() {
        return refundService.getAllRefunds();
    }

    @PostMapping("/{refundId}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public TransactionResponse confirmRefund(@PathVariable Long refundId,
            @RequestBody RefundConfirmationRequest request) {
        return refundService.confirmRefund(refundId, request);
    }
}

