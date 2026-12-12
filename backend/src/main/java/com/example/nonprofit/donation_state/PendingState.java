package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class PendingState implements DonationState {
    @Override public void complete(Donation donation) { donation.transitionTo(DonationStatus.COMPLETED); }
    @Override public void cancel(Donation donation) { donation.transitionTo(DonationStatus.CANCELLED); }
    @Override public void refund(Donation donation) { throw invalidTransition(); }
    @Override public DonationStatus getStatus() { return DonationStatus.PENDING; }

    private ResponseStatusException invalidTransition() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "A pending donation cannot be refunded");
    }
}
