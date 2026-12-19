package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.dto.PaymentUpdateRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.services.PaymentService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class UserPaymentHandler {

    private final PaymentService real;
    private final DonationOperations donations;

    public UserPaymentHandler(PaymentService real, DonationOperations donations) {
        this.real = real;
        this.donations = donations;
    }

    public TransactionResponse processPayment(Long donationId, PaymentRequest request) {
        donations.getById(donationId);
        return real.processPayment(donationId, request);
    }

    public List<TransactionResponse> getAllPayments() {
        Set<Long> mine = donations.getAll().stream()
                .map(d -> d.getId())
                .collect(Collectors.toSet());
        return real.getAllPayments().stream()
                .filter(t -> mine.contains(t.getDonationId()))
                .collect(Collectors.toList());
    }

    public List<TransactionResponse> getPayments(Long donationId) {
        donations.getById(donationId);
        return real.getPayments(donationId);
    }

}
