package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.dto.PaymentUpdateRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.services.PaymentService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AdminPaymentHandler {

    private final PaymentService real;

    public AdminPaymentHandler(PaymentService real) {
        this.real = real;
    }

    public TransactionResponse processPayment(Long donationId, PaymentRequest request) {
        throw new AccessDeniedException("Admins cannot pay on behalf of a user");
    }

    public TransactionResponse confirmReceipt(Long donationId) {
        return real.confirmReceipt(donationId);
    }

    public List<TransactionResponse> getAllPayments() {
        return real.getAllPayments();
    }

    public List<TransactionResponse> getPayments(Long donationId) {
        return real.getPayments(donationId);
    }

    public TransactionResponse updatePayment(Long id, PaymentUpdateRequest request) {
        return real.updatePayment(id, request);
    }

    public void deletePayment(Long id) {
        real.deletePayment(id);
    }
}
