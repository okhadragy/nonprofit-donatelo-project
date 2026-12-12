package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class CancelledState implements DonationState {
    @Override public void complete(Donation donation) { throw invalidTransition(); }
    @Override public void cancel(Donation donation) { throw invalidTransition(); }
    @Override public void refund(Donation donation) { throw invalidTransition(); }
    @Override public DonationStatus getStatus() { return DonationStatus.CANCELLED; }

    private ResponseStatusException invalidTransition() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "A cancelled donation cannot change state");
    }
}
