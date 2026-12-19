package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class CompletedState implements DonationState {
    private final Donation donation;

    public CompletedState(Donation donation) {
        this.donation = donation;
    }

    @Override public boolean canTransitionTo(DonationState next) {
        return next == donation.getRefundedState();
    }

    @Override public void complete() { throw invalidTransition(); }
    @Override public void cancel() { throw invalidTransition(); }
    @Override public void refund() { donation.setState(donation.getRefundedState()); }
    @Override public DonationStatus getStatus() { return DonationStatus.COMPLETED; }

    private ResponseStatusException invalidTransition() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "A completed donation cannot be completed or cancelled again");
    }
}
