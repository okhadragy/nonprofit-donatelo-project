package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;

public interface DonationState {
    void complete(Donation donation);
    void cancel(Donation donation);
    void refund(Donation donation);
    DonationStatus getStatus();
}
