package com.example.nonprofit.models.payments;

import com.example.nonprofit.models.donations.Donation;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    // Set for payment transactions. Refunds resolve their donation through originalTransaction.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donation_id")
    private Donation donation;

    // Set only for refunds; the original payment remains unchanged.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_transaction_id")
    private Transaction originalTransaction;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 20)
    private String method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    private String providerReference;

    @Column(length = 500)
    private String failureReason;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    protected Transaction() {}

    public Transaction(Donation donation, BigDecimal amount, String method) {
        this.type = TransactionType.PAYMENT;
        this.donation = donation;
        this.amount = amount;
        this.method = method;
        this.status = TransactionStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public Transaction(Transaction originalPayment) {
        if (originalPayment == null || originalPayment.getType() != TransactionType.PAYMENT) {
            throw new IllegalArgumentException("A refund must reference a payment transaction");
        }
        this.type = TransactionType.REFUND;
        this.originalTransaction = originalPayment;
        this.amount = originalPayment.getAmount();
        this.status = TransactionStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public TransactionType getType() { return type; }
    public Donation getDonation() {
        return donation != null ? donation
                : originalTransaction == null ? null : originalTransaction.getDonation();
    }
    public Transaction getOriginalTransaction() { return originalTransaction; }
    public BigDecimal getAmount() { return amount; }
    public String getMethod() {
        return type == TransactionType.REFUND && originalTransaction != null
                ? originalTransaction.getMethod() : method;
    }
    public TransactionStatus getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public String getFailureReason() { return failureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }

    public void updateDetails(BigDecimal amount, String method, TransactionStatus status,
            String providerReference, String failureReason) {
        requireType(TransactionType.PAYMENT);
        this.amount = amount;
        this.method = method;
        this.status = status;
        this.providerReference = providerReference;
        this.failureReason = failureReason;
        this.completedAt = status == TransactionStatus.PENDING ? null : LocalDateTime.now();
    }

    public void succeed(String providerReference) {
        this.status = TransactionStatus.SUCCEEDED;
        this.providerReference = providerReference;
        this.failureReason = null;
        this.completedAt = LocalDateTime.now();
    }

    public void fail(String reason, String providerReference) {
        this.status = TransactionStatus.FAILED;
        this.failureReason = reason;
        this.providerReference = providerReference;
        this.completedAt = LocalDateTime.now();
    }

    public void failRefund(String reason) {
        requireType(TransactionType.REFUND);
        fail(reason, null);
    }

    private void requireType(TransactionType expected) {
        if (type != expected) {
            throw new IllegalStateException("Operation is valid only for " + expected + " transactions");
        }
    }
}
