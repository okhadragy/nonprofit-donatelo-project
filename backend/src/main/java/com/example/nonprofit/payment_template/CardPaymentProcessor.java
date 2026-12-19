package com.example.nonprofit.payment_template;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.payment_gateway.GatewayResult;
import com.example.nonprofit.payment_gateway.PaymentGateway;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class CardPaymentProcessor extends PaymentProcessor {
    private final PaymentGateway paymentGateway;

    public CardPaymentProcessor(TransactionRepository transactionRepository,
            DonationRepository donationRepository, PaymentGateway paymentGateway) {
        super(transactionRepository, donationRepository);
        this.paymentGateway = paymentGateway;
    }

    @Override
    protected void validate(Donation donation, PaymentRequest request) {
        if (!"CARD".equalsIgnoreCase(donation.getMethod())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Online payment is available only for card donations");
        }
        if (request == null || request.getPaymentToken() == null || request.getPaymentToken().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A payment token is required; raw card details must not be sent or stored");
        }
    }

    @Override
    protected Transaction execute(Transaction transaction, PaymentRequest request) {
        transaction = transactionRepository.saveAndFlush(transaction);
        try {
            GatewayResult result = paymentGateway.charge(transaction.getAmount(), request.getPaymentToken());
            if (result != null && result.isSuccessful()) {
                transaction.succeed(result.getProviderReference());
            } else {
                String reason = result == null ? "Payment provider returned no result" : result.getFailureReason();
                transaction.fail(reason == null || reason.isBlank() ? "Payment was declined" : reason,
                        result == null ? null : result.getProviderReference());
            }
        } catch (RuntimeException ex) {
            transaction.fail("Payment provider could not complete the charge", null);
        }
        return transaction;
    }
}
