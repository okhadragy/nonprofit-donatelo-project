package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.dto.PaymentUpdateRequest;
import com.example.nonprofit.dto.TransactionResponse;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Primary
public class PaymentServiceProxy implements PaymentOperations {

    private final AdminPaymentHandler adminHandler;
    private final UserPaymentHandler userHandler;
    private final AccessPolicy policy;

    public PaymentServiceProxy(AdminPaymentHandler adminHandler,
                               UserPaymentHandler userHandler,
                               AccessPolicy policy) {
        this.adminHandler = adminHandler;
        this.userHandler = userHandler;
        this.policy = policy;
    }

    private boolean isAdmin() {
        return policy.isAdmin(policy.currentUser());
    }

    @Override
    public TransactionResponse processPayment(Long donationId, PaymentRequest request) {
        return isAdmin() ? adminHandler.processPayment(donationId, request) : userHandler.processPayment(donationId, request);
    }

    @Override
    public TransactionResponse confirmReceipt(Long donationId) {
        policy.requireAdmin();
        return adminHandler.confirmReceipt(donationId);
    }

    @Override
    public List<TransactionResponse> getAllPayments() {
        return isAdmin() ? adminHandler.getAllPayments() : userHandler.getAllPayments();
    }

    @Override
    public List<TransactionResponse> getPayments(Long donationId) {
        return isAdmin() ? adminHandler.getPayments(donationId) : userHandler.getPayments(donationId);
    }

    @Override
    public TransactionResponse updatePayment(Long id, PaymentUpdateRequest request) {
        policy.requireAdmin();
        return adminHandler.updatePayment(id, request);
    }

    @Override
    public void deletePayment(Long id) {
        policy.requireAdmin();
        adminHandler.deletePayment(id);
    }
}
