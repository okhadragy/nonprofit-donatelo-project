package com.example.nonprofit.models.donations;

import com.example.nonprofit.donation_state.DonationState;
import com.example.nonprofit.donation_state.DonationStateFactory;
import com.example.nonprofit.models.users.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.Date;

@Entity
@Table(name = "donations")
public class Donation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date date;

    @Column(nullable = false)
    private String method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DonationStatus status = DonationStatus.PENDING;

    @Transient
    private DonationState state = DonationStateFactory.fromStatus(DonationStatus.PENDING);

    @ManyToOne
    @JoinColumn(name = "donation_type_id")
    private DonationType donationType;

    @ManyToOne
    @JoinColumn(name = "donor_id")
    private User donor;

    public Donation() {}

    public Donation(BigDecimal amount, Date date, String method, DonationType donationType) {
        this.amount = amount;
        this.date = date;
        this.method = method;
        this.donationType = donationType;
        restoreState();
    }

    @PostLoad
    @PostPersist
    @PostUpdate
    private void restoreState() {
        if (status == null) status = DonationStatus.PENDING;
        state = DonationStateFactory.fromStatus(status);
    }

    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Date getDate() { return date; }
    public void setDate(Date date) { this.date = date; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public DonationType getDonationType() { return donationType; }
    public void setDonationType(DonationType donationType) { this.donationType = donationType; }
    public User getDonor() { return donor; }
    public void setDonor(User donor) { this.donor = donor; }
    public DonationStatus getStatus() { return status; }

    public void complete() {
        ensureStateIsRestored();
        state.complete(this);
    }

    public void cancel() {
        ensureStateIsRestored();
        state.cancel(this);
    }

    public void refund() {
        ensureStateIsRestored();
        state.refund(this);
    }

    public void transitionTo(DonationStatus newStatus) {
        boolean pendingTransition = status == DonationStatus.PENDING
                && (newStatus == DonationStatus.COMPLETED || newStatus == DonationStatus.CANCELLED);
        boolean refundTransition = status == DonationStatus.COMPLETED
                && newStatus == DonationStatus.REFUNDED;
        if (!pendingTransition && !refundTransition) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Invalid donation state transition");
        }
        this.status = newStatus;
        this.state = DonationStateFactory.fromStatus(newStatus);
    }

    private void ensureStateIsRestored() {
        if (state == null) restoreState();
    }

    public String getDescription() {
        return "Donation of " + amount + " via " + method;
    }

    public double getCost() {
        return amount != null ? amount.doubleValue() : 0.0;
    }
}


