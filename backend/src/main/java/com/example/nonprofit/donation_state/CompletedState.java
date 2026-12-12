package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class CompletedState implements DonationState {
    @Override public void complete(Donation donation) { throw invalidTransition(); }
    @Override public void cancel(Donation donation) { throw invalidTransition(); }
    @Override public void refund(Donation donation) { donation.transitionTo(DonationStatus.REFUNDED); }
    @Override public DonationStatus getStatus() { return DonationStatus.COMPLETED; }

    private ResponseStatusException invalidTransition() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "A completed donation cannot be completed or cancelled again");
    }
}
