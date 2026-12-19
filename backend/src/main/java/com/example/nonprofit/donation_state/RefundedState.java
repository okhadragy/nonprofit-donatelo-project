package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class RefundedState implements DonationState {
    private final Donation donation;

    public RefundedState(Donation donation) {
        this.donation = donation;
    }

    @Override public void complete() { throw invalidTransition(); }
    @Override public void cancel() { throw invalidTransition(); }
    @Override public void refund() { throw invalidTransition(); }
    @Override public DonationStatus getStatus() { return DonationStatus.REFUNDED; }

    private ResponseStatusException invalidTransition() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "A refunded donation cannot change state");
    }
}
