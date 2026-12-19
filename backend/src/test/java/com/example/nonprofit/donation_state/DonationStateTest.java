package com.example.nonprofit.donation_state;

import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class DonationStateTest {
    private final Donation donation = new Donation();

    @Test
    void concreteStatesChangeTheirContextAndStoredStatus() {
        assertInstanceOf(PendingState.class, donation.getState());
        donation.getState().complete();
        assertInstanceOf(CompletedState.class, donation.getState());
        assertEquals(DonationStatus.COMPLETED, donation.getStatus());
        donation.refund();
        assertInstanceOf(RefundedState.class, donation.getState());
        assertEquals(DonationStatus.REFUNDED, donation.getStatus());
        assertThrows(ResponseStatusException.class, donation::refund);
    }

    @Test
    void cancellationIsFinalEvenWithAnOldStateReference() {
        DonationState pending = donation.getState();
        donation.cancel();
        assertThrows(ResponseStatusException.class, pending::complete);
        assertThrows(ResponseStatusException.class, donation::refund);
        assertInstanceOf(CancelledState.class, donation.getState());
        assertEquals(DonationStatus.CANCELLED, donation.getStatus());
    }

    @Test
    void setterRejectsInvalidTransitionsAndForeignStates() {
        assertThrows(ResponseStatusException.class, () -> donation.setState(new RefundedState(donation)));
        assertThrows(ResponseStatusException.class, () -> donation.setState(new CompletedState(new Donation())));
        assertEquals(DonationStatus.PENDING, donation.getStatus());
    }

    @Test
    void transitionsReuseEachDonationsOwnStates() {
        Donation other = new Donation();
        assertNotSame(donation.getPendingState(), other.getPendingState());
        assertSame(donation.getPendingState(), donation.getState());
        DonationState completed = donation.getCompletedState();
        DonationState refunded = donation.getRefundedState();
        DonationState cancelled = other.getCancelledState();
        donation.complete();
        assertSame(completed, donation.getState());
        donation.refund();
        assertSame(refunded, donation.getState());
        other.cancel();
        assertSame(cancelled, other.getState());
    }
}
