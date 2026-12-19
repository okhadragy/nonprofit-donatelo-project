package com.example.nonprofit.models.donations;

import com.example.nonprofit.donation_state.DonationState;
import com.example.nonprofit.donation_state.PendingState;
import com.example.nonprofit.donation_state.CompletedState;
import com.example.nonprofit.donation_state.CancelledState;
import com.example.nonprofit.donation_state.RefundedState;
import com.example.nonprofit.models.users.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
    private final DonationState pendingState = new PendingState(this);

    @Transient
    private final DonationState completedState = new CompletedState(this);

    @Transient
    private final DonationState cancelledState = new CancelledState(this);

    @Transient
    private final DonationState refundedState = new RefundedState(this);

    @Transient
    private DonationState state = pendingState;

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
    }

    @PostLoad
    @PostPersist
    @PostUpdate
    private void restoreState() {
        if (status == null) status = DonationStatus.PENDING;
        state = switch (status) {
            case PENDING -> pendingState;
            case COMPLETED -> completedState;
            case CANCELLED -> cancelledState;
            case REFUNDED -> refundedState;
        };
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

    @JsonIgnore
    public DonationState getPendingState() { return pendingState; }

    @JsonIgnore
    public DonationState getCompletedState() { return completedState; }

    @JsonIgnore
    public DonationState getCancelledState() { return cancelledState; }

    @JsonIgnore
    public DonationState getRefundedState() { return refundedState; }

    @JsonIgnore
    public DonationState getState() {
        if (state == null) restoreState();
        return state;
    }

    public void setState(DonationState next) {
        if (!getState().canTransitionTo(next)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Invalid donation state transition");
        }
        state = next;
        status = next.getStatus();
    }

    public void complete() { getState().complete(); }
    public void cancel() { getState().cancel(); }
    public void refund() { getState().refund(); }

    public String getDescription() {
        return "Donation of " + amount + " via " + method;
    }

    public double getCost() {
        return amount != null ? amount.doubleValue() : 0.0;
    }
}


