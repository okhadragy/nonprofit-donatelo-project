package com.example.nonprofit.controllers;


import com.example.nonprofit.access_proxy.PaymentOperations;
import com.example.nonprofit.access_proxy.RefundOperations;

import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.dto.PaymentUpdateRequest;
import com.example.nonprofit.dto.TransactionResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentOperations paymentService;
    private final RefundOperations refundService;

    public PaymentController(PaymentOperations paymentService, RefundOperations refundService) {
        this.paymentService = paymentService;
        this.refundService = refundService;
    }

    @PutMapping("/{id}")
    public TransactionResponse updatePayment(@PathVariable Long id,
            @RequestBody PaymentUpdateRequest request) {
        return paymentService.updatePayment(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePayment(@PathVariable Long id) {
        paymentService.deletePayment(id);
    }

    @GetMapping("/{paymentId}/refunds")
    public List<TransactionResponse> getRefunds(@PathVariable Long paymentId) {
        return refundService.getRefundsForPayment(paymentId);
    }

    @PostMapping("/{paymentId}/refunds")
    public TransactionResponse startFullRefund(@PathVariable Long paymentId) {
        return refundService.startFullRefund(paymentId);
    }

    @GetMapping
    public List<TransactionResponse> getAllPayments() {
        return paymentService.getAllPayments();
    }
}



