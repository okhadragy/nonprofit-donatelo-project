package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.RefundConfirmationRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.services.RefundService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AdminRefundHandler {

    private final RefundService real;

    public AdminRefundHandler(RefundService real) {
        this.real = real;
    }

    public TransactionResponse startFullRefund(Long paymentId) {
        return real.startFullRefund(paymentId);
    }

    public TransactionResponse confirmRefund(Long refundId, RefundConfirmationRequest request) {
        return real.confirmRefund(refundId, request);
    }

    public List<TransactionResponse> getAllRefunds() {
        return real.getAllRefunds();
    }

    public List<TransactionResponse> getRefundsForPayment(Long paymentId) {
        return real.getRefundsForPayment(paymentId);
    }
}
