package com.example.nonprofit.payment_template;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.models.payments.TransactionStatus;
import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public abstract class PaymentProcessor {
    protected final TransactionRepository transactionRepository;
    private final DonationRepository donationRepository;

    protected PaymentProcessor(TransactionRepository transactionRepository, DonationRepository donationRepository) {
        this.transactionRepository = transactionRepository;
        this.donationRepository = donationRepository;
    }

    public final TransactionResponse process(Long donationId, PaymentRequest request) {
        Donation donation = donationRepository.findById(donationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donation not found"));
        if (donation.getStatus() != DonationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payments can be processed only for pending donations");
        }
        validate(donation, request);
        Transaction transaction = new Transaction(donation, donation.getAmount(), donation.getMethod());
        transaction = execute(transaction, request);
        if (transaction.getStatus() == TransactionStatus.SUCCEEDED) {
            donation.complete();
            donationRepository.save(donation);
        }
        return TransactionResponse.fromEntity(transactionRepository.save(transaction));
    }

    protected abstract void validate(Donation donation, PaymentRequest request);

    protected abstract Transaction execute(Transaction transaction, PaymentRequest request);
}
