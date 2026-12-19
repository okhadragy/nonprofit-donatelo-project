package com.example.nonprofit.payment_template;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;
import java.util.UUID;

public final class ManualPaymentProcessor extends PaymentProcessor {
    public ManualPaymentProcessor(TransactionRepository transactionRepository,
            DonationRepository donationRepository) {
        super(transactionRepository, donationRepository);
    }

    @Override
    protected void validate(Donation donation, PaymentRequest request) {
        String method = donation.getMethod().toUpperCase(Locale.ROOT);
        if (!method.equals("CASH") && !method.equals("CHECK")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Staff receipt confirmation is available only for cash or check donations");
        }
    }

    @Override
    protected Transaction execute(Transaction transaction, PaymentRequest request) {
        transaction.succeed("MANUAL-" + UUID.randomUUID());
        return transaction;
    }
}
