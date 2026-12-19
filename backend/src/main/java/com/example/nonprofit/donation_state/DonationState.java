package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.DonationStatus;

public interface DonationState {
    default boolean canTransitionTo(DonationState next) { return false; }
    void complete();
    void cancel();
    void refund();
    DonationStatus getStatus();
}
