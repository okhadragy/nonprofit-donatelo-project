package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.RefundConfirmationRequest;
import com.example.nonprofit.dto.TransactionResponse;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Primary
public class RefundServiceProxy implements RefundOperations {

    private final AdminRefundHandler adminHandler;
    private final UserRefundHandler userHandler;
    private final AccessPolicy policy;

    public RefundServiceProxy(AdminRefundHandler adminHandler,
                              UserRefundHandler userHandler,
                              AccessPolicy policy) {
        this.adminHandler = adminHandler;
        this.userHandler = userHandler;
        this.policy = policy;
    }

    private boolean isAdmin() {
        return policy.isAdmin(policy.currentUser());
    }

    @Override
    public TransactionResponse startFullRefund(Long paymentId) {
        policy.requireAdmin();
        return adminHandler.startFullRefund(paymentId);
    }

    @Override
    public TransactionResponse confirmRefund(Long refundId, RefundConfirmationRequest request) {
        policy.requireAdmin();
        return adminHandler.confirmRefund(refundId, request);
    }

    @Override
    public List<TransactionResponse> getAllRefunds() {
        return isAdmin() ? adminHandler.getAllRefunds() : userHandler.getAllRefunds();
    }

    @Override
    public List<TransactionResponse> getRefundsForPayment(Long paymentId) {
        return isAdmin() ? adminHandler.getRefundsForPayment(paymentId) : userHandler.getRefundsForPayment(paymentId);
    }
}
