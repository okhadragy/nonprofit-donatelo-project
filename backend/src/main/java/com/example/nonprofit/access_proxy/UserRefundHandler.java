package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.RefundConfirmationRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.services.RefundService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class UserRefundHandler {

    private final RefundService real;
    private final DonationOperations donations;

    public UserRefundHandler(RefundService real, DonationOperations donations) {
        this.real = real;
        this.donations = donations;
    }

    public List<TransactionResponse> getAllRefunds() {
        return onlyMine(real.getAllRefunds());
    }

    public List<TransactionResponse> getRefundsForPayment(Long paymentId) {
        return onlyMine(real.getRefundsForPayment(paymentId));
    }

    private List<TransactionResponse> onlyMine(List<TransactionResponse> all) {
        Set<Long> mine = donations.getAll().stream()
                .map(d -> d.getId())
                .collect(Collectors.toSet());
        return all.stream()
                .filter(t -> mine.contains(t.getDonationId()))
                .collect(Collectors.toList());
    }
}
