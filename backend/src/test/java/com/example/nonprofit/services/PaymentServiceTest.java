package com.example.nonprofit.services;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.models.payments.TransactionStatus;
import com.example.nonprofit.payment_gateway.GatewayResult;
import com.example.nonprofit.payment_gateway.PaymentGateway;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    private final DonationRepository donations = mock(DonationRepository.class);
    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final PaymentGateway gateway = mock(PaymentGateway.class);
    private final PaymentService service = new PaymentService(transactions, donations, gateway);
    private final Donation donation = new Donation();
    private final PaymentRequest request = new PaymentRequest();

    @BeforeEach
    void setUp() {
        donation.setMethod("CARD");
        donation.setAmount(BigDecimal.TEN);
        request.setPaymentToken("token");
        when(donations.findById(1L)).thenReturn(Optional.of(donation));
        when(transactions.saveAndFlush(any(Transaction.class))).thenAnswer(call -> call.getArgument(0));
        when(transactions.save(any(Transaction.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void cardRecordsAttemptBeforeCharging() {
        when(gateway.charge(BigDecimal.TEN, "token")).thenReturn(new GatewayResult(true, "ref", null));
        var response = service.processPayment(1L, request);
        assertEquals("ref", response.getProviderReference());
        assertEquals(TransactionStatus.SUCCEEDED, response.getStatus());
        assertEquals(DonationStatus.COMPLETED, donation.getStatus());
        var order = inOrder(transactions, gateway, donations);
        order.verify(transactions).saveAndFlush(any(Transaction.class));
        order.verify(gateway).charge(BigDecimal.TEN, "token");
        order.verify(donations).save(donation);
        order.verify(transactions).save(any(Transaction.class));
    }

    @Test
    void failedChargesLeaveDonationPendingForRetry() {
        when(gateway.charge(BigDecimal.TEN, "token"))
                .thenReturn(new GatewayResult(false, "ref", "Declined"))
                .thenReturn(null)
                .thenThrow(new IllegalStateException());
        for (String reason : new String[]{"Declined", "Payment provider returned no result",
                "Payment provider could not complete the charge"}) {
            var response = service.processPayment(1L, request);
            assertEquals(TransactionStatus.FAILED, response.getStatus());
            assertEquals(reason, response.getFailureReason());
            assertEquals(DonationStatus.PENDING, donation.getStatus());
        }
        verify(donations, never()).save(donation);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cash", "CHECK"})
    void manualReceiptCompletesOnceWithoutCharging(String method) {
        donation.setMethod(method);
        var response = service.confirmReceipt(1L);
        assertTrue(response.getProviderReference().startsWith("MANUAL-"));
        assertEquals(DonationStatus.COMPLETED, donation.getStatus());
        var error = assertThrows(ResponseStatusException.class, () -> service.confirmReceipt(1L));
        assertEquals(409, error.getStatusCode().value());
        verifyNoInteractions(gateway);
        verify(transactions, never()).saveAndFlush(any(Transaction.class));
    }

    @Test
    void invalidRequestsStopBeforePersistence() {
        assertThrows(ResponseStatusException.class, () -> service.confirmReceipt(1L));
        assertThrows(ResponseStatusException.class, () -> service.processPayment(1L, new PaymentRequest()));
        donation.setMethod("CASH");
        assertThrows(ResponseStatusException.class, () -> service.processPayment(1L, request));
        verifyNoInteractions(transactions, gateway);
    }
}
