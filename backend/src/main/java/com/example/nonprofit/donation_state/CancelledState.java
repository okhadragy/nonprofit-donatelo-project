package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class CancelledState implements DonationState {
    private final Donation donation;

    public CancelledState(Donation donation) {
        this.donation = donation;
    }

    @Override public void complete() { throw invalidTransition(); }
    @Override public void cancel() { throw invalidTransition(); }
    @Override public void refund() { throw invalidTransition(); }
    @Override public DonationStatus getStatus() { return DonationStatus.CANCELLED; }

    private ResponseStatusException invalidTransition() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "A cancelled donation cannot change state");
    }
}
