package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.RefundOperations;

import com.example.nonprofit.dto.RefundConfirmationRequest;
import com.example.nonprofit.dto.TransactionResponse;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/refunds")
public class RefundController {
    private final RefundOperations refundService;

    public RefundController(RefundOperations refundService) {
        this.refundService = refundService;
    }

    @GetMapping
    public List<TransactionResponse> getAllRefunds() {
        return refundService.getAllRefunds();
    }

    @PostMapping("/{refundId}/confirm")
    public TransactionResponse confirmRefund(@PathVariable Long refundId,
            @RequestBody RefundConfirmationRequest request) {
        return refundService.confirmRefund(refundId, request);
    }
}

