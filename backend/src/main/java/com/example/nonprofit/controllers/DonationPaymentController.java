package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.PaymentOperations;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.dto.TransactionResponse;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/donations/{donationId}/payments")
public class DonationPaymentController {
    private final PaymentOperations paymentService;

    public DonationPaymentController(PaymentOperations paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public TransactionResponse processPayment(@PathVariable Long donationId,
            @RequestBody PaymentRequest request) {
        return paymentService.processPayment(donationId, request);
    }

    @PostMapping("/confirm-receipt")
    public TransactionResponse confirmReceipt(@PathVariable Long donationId) {
        return paymentService.confirmReceipt(donationId);
    }

    @GetMapping
    public List<TransactionResponse> getPayments(@PathVariable Long donationId) {
        return paymentService.getPayments(donationId);
    }
}




