package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.DonationStatus;

public final class DonationStateFactory {
    private DonationStateFactory() {}

    public static DonationState fromStatus(DonationStatus status) {
        if (status == null || status == DonationStatus.PENDING) return new PendingState();
        if (status == DonationStatus.COMPLETED) return new CompletedState();
        if (status == DonationStatus.CANCELLED) return new CancelledState();
        if (status == DonationStatus.REFUNDED) return new RefundedState();
        throw new IllegalArgumentException("Unsupported donation status: " + status);
    }
}
