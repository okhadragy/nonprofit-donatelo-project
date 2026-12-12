package com.example.nonprofit.controllers;

import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.dto.PaymentUpdateRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.services.PaymentService;
import com.example.nonprofit.services.RefundService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;
    private final RefundService refundService;

    public PaymentController(PaymentService paymentService, RefundService refundService) {
        this.paymentService = paymentService;
        this.refundService = refundService;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TransactionResponse updatePayment(@PathVariable Long id,
            @RequestBody PaymentUpdateRequest request) {
        return paymentService.updatePayment(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePayment(@PathVariable Long id) {
        paymentService.deletePayment(id);
    }

    @GetMapping("/{paymentId}/refunds")
    public List<TransactionResponse> getRefunds(@PathVariable Long paymentId) {
        return refundService.getRefundsForPayment(paymentId);
    }

    @PostMapping("/{paymentId}/refunds")
    @PreAuthorize("hasRole('ADMIN')")
    public TransactionResponse startFullRefund(@PathVariable Long paymentId) {
        return refundService.startFullRefund(paymentId);
    }

    @GetMapping
    public List<TransactionResponse> getAllPayments() {
        return paymentService.getAllPayments();
    }
}



