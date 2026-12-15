package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.RefundConfirmationRequest;
import com.example.nonprofit.dto.TransactionResponse;
import java.util.List;

public interface RefundOperations {
    TransactionResponse startFullRefund(Long paymentId);
    TransactionResponse confirmRefund(Long refundId, RefundConfirmationRequest request);
    List<TransactionResponse> getAllRefunds();
    List<TransactionResponse> getRefundsForPayment(Long paymentId);
}
