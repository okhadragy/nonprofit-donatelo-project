package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.dto.PaymentUpdateRequest;
import com.example.nonprofit.dto.TransactionResponse;
import java.util.List;

public interface PaymentOperations {
    TransactionResponse processPayment(Long donationId, PaymentRequest request);
    TransactionResponse confirmReceipt(Long donationId);
    List<TransactionResponse> getAllPayments();
    List<TransactionResponse> getPayments(Long donationId);
    TransactionResponse updatePayment(Long id, PaymentUpdateRequest request);
    void deletePayment(Long id);
}
