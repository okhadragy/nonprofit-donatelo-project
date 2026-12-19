package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class PendingState implements DonationState {
    private final Donation donation;

    public PendingState(Donation donation) {
        this.donation = donation;
    }

    @Override public boolean canTransitionTo(DonationState next) {
        return next == donation.getCompletedState() || next == donation.getCancelledState();
    }

    @Override public void complete() { donation.setState(donation.getCompletedState()); }
    @Override public void cancel() { donation.setState(donation.getCancelledState()); }
    @Override public void refund() { throw invalidTransition(); }
    @Override public DonationStatus getStatus() { return DonationStatus.PENDING; }

    private ResponseStatusException invalidTransition() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "A pending donation cannot be refunded");
    }
}
