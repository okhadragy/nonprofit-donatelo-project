package com.example.nonprofit.dto;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.models.payments.TransactionType;
import com.example.nonprofit.models.payments.TransactionStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Shared API representation for payment and refund transaction rows. */
public class TransactionResponse {
    private final Long transactionId;
    private final TransactionType type;
    private final Long originalTransactionId;
    private final Long donationId;
    private final String donorName;
    private final DonationStatus donationStatus;
    private final BigDecimal amount;
    private final String method;
    private final TransactionStatus status;
    private final String providerReference;
    private final String failureReason;
    private final LocalDateTime createdAt;
    private final LocalDateTime completedAt;

    private TransactionResponse(Transaction transaction) {
        Transaction original = transaction.getOriginalTransaction();
        Donation donation = transaction.getDonation();
        transactionId = transaction.getId();
        type = transaction.getType();
        originalTransactionId = original == null ? null : original.getId();
        donationId = donation == null ? null : donation.getId();
        donorName = donation == null || donation.getDonor() == null ? null : donation.getDonor().getName();
        donationStatus = donation == null ? null : donation.getStatus();
        amount = transaction.getAmount();
        method = transaction.getMethod();
        status = transaction.getStatus();
        providerReference = transaction.getProviderReference();
        failureReason = transaction.getFailureReason();
        createdAt = transaction.getCreatedAt();
        completedAt = transaction.getCompletedAt();
    }

    public static TransactionResponse fromEntity(Transaction transaction) {
        return new TransactionResponse(transaction);
    }

    // Compatibility aliases keep the current Payments page and endpoints stable.
    public Long getRefundId() { return type == TransactionType.REFUND ? transactionId : null; }
    public Long getPaymentId() { return type == TransactionType.REFUND ? originalTransactionId : null; }
    public Long getTransactionId() { return transactionId; }
    public TransactionType getType() { return type; }
    public Long getOriginalTransactionId() { return originalTransactionId; }
    public Long getDonationId() { return donationId; }
    public String getDonorName() { return donorName; }
    public DonationStatus getDonationStatus() { return donationStatus; }
    public BigDecimal getAmount() { return amount; }
    public String getMethod() { return method; }
    public TransactionStatus getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public String getFailureReason() { return failureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
}
