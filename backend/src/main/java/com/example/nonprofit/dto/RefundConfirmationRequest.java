package com.example.nonprofit.dto;

import com.example.nonprofit.models.payments.TransactionStatus;

public class RefundConfirmationRequest {
    private TransactionStatus status;
    private String failureReason;

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
