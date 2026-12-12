package com.example.nonprofit.dto;

import com.example.nonprofit.models.payments.TransactionStatus;
import java.math.BigDecimal;

public class PaymentUpdateRequest {
    private BigDecimal amount;
    private String method;
    private TransactionStatus status;
    private String providerReference;
    private String failureReason;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }
    public String getProviderReference() { return providerReference; }
    public void setProviderReference(String providerReference) { this.providerReference = providerReference; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
