package com.example.nonprofit.services;

import com.example.nonprofit.access_proxy.PaymentOperations;

import com.example.nonprofit.dto.PaymentRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.dto.PaymentUpdateRequest;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.models.payments.TransactionStatus;
import com.example.nonprofit.models.payments.TransactionType;
import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.payment_gateway.PaymentGateway;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.TransactionRepository;
import com.example.nonprofit.payment_template.CardPaymentProcessor;
import com.example.nonprofit.payment_template.ManualPaymentProcessor;
import com.example.nonprofit.payment_template.PaymentProcessor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class PaymentService implements PaymentOperations {
    private final TransactionRepository transactionRepository;
    private final DonationRepository donationRepository;
    private final PaymentProcessor cardProcessor;
    private final PaymentProcessor manualProcessor;

    public PaymentService(TransactionRepository transactionRepository,
            DonationRepository donationRepository, PaymentGateway paymentGateway) {
        this.transactionRepository = transactionRepository;
        this.donationRepository = donationRepository;
        this.cardProcessor = new CardPaymentProcessor(transactionRepository, donationRepository, paymentGateway);
        this.manualProcessor = new ManualPaymentProcessor(transactionRepository, donationRepository);
    }

    @Transactional
    public TransactionResponse processPayment(Long donationId, PaymentRequest request) {
        return cardProcessor.process(donationId, request);
    }

    @Transactional
    public TransactionResponse confirmReceipt(Long donationId) {
        return manualProcessor.process(donationId, null);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAllPayments() {
        return transactionRepository.findAllByTypeOrderByCreatedAtDesc(TransactionType.PAYMENT).stream()
                .map(TransactionResponse::fromEntity).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getPayments(Long donationId) {
        if (!donationRepository.existsById(donationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Donation not found");
        }
        return transactionRepository.findByDonationIdAndTypeOrderByCreatedAtDesc(
                donationId, TransactionType.PAYMENT).stream()
                .map(TransactionResponse::fromEntity).collect(Collectors.toList());
    }

    @Transactional
    public TransactionResponse updatePayment(Long id, PaymentUpdateRequest request) {
        Transaction transaction = findPayment(id);
        if (request == null || request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment amount must be greater than zero");
        }
        if (request.getMethod() == null || !List.of("CASH", "CARD", "CHECK")
                .contains(request.getMethod().trim().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Method must be Cash, Card, or Check");
        }
        if (request.getStatus() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment status is required");
        }
        if (request.getProviderReference() != null && request.getProviderReference().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provider reference is too long");
        }
        if (request.getFailureReason() != null && request.getFailureReason().length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failure details are too long");
        }

        Donation donation = transaction.getDonation();
        TransactionStatus nextStatus = request.getStatus();
        if (donation.getStatus() == DonationStatus.REFUNDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payments for a refunded donation cannot be edited");
        }
        if (transactionRepository.existsByOriginalTransactionIdAndTypeAndStatusIn(transaction.getId(),
                TransactionType.REFUND, List.of(TransactionStatus.PENDING, TransactionStatus.SUCCEEDED,
                        TransactionStatus.FAILED))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A payment with refund history cannot be edited");
        }
        if (donation.getStatus() == DonationStatus.CANCELLED && nextStatus == TransactionStatus.SUCCEEDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A payment for a cancelled donation cannot be marked successful");
        }

        if ((donation.getStatus() == DonationStatus.COMPLETED || donation.getStatus() == DonationStatus.REFUNDED)
                && transaction.getStatus() == TransactionStatus.SUCCEEDED
                && nextStatus != TransactionStatus.SUCCEEDED
                && transactionRepository.countByDonationIdAndTypeAndStatusAndIdNot(
                        donation.getId(), TransactionType.PAYMENT, TransactionStatus.SUCCEEDED,
                        transaction.getId()) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A completed donation must keep at least one successful payment");
        }

        transaction.updateDetails(request.getAmount(), request.getMethod().trim().toUpperCase(Locale.ROOT),
                nextStatus, request.getProviderReference(),
                nextStatus == TransactionStatus.FAILED ? request.getFailureReason() : null);
        if (nextStatus == TransactionStatus.SUCCEEDED && donation.getStatus() == DonationStatus.PENDING) {
            donation.complete();
            donationRepository.save(donation);
        }
        return TransactionResponse.fromEntity(transactionRepository.save(transaction));
    }

    @Transactional
    public void deletePayment(Long id) {
        Transaction transaction = findPayment(id);
        Donation donation = transaction.getDonation();
        if (transactionRepository.existsByOriginalTransactionIdAndTypeAndStatusIn(transaction.getId(),
                TransactionType.REFUND, List.of(TransactionStatus.PENDING, TransactionStatus.SUCCEEDED,
                        TransactionStatus.FAILED))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A payment with refund history cannot be deleted");
        }
        if ((donation.getStatus() == DonationStatus.COMPLETED || donation.getStatus() == DonationStatus.REFUNDED)
                && transaction.getStatus() == TransactionStatus.SUCCEEDED
                && transactionRepository.countByDonationIdAndTypeAndStatusAndIdNot(
                        donation.getId(), TransactionType.PAYMENT, TransactionStatus.SUCCEEDED,
                        transaction.getId()) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete the only successful payment for a completed donation. Delete the donation permanently instead.");
        }
        transactionRepository.delete(transaction);
    }

    private Transaction findPayment(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (transaction.getType() != TransactionType.PAYMENT) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found");
        }
        return transaction;
    }
}
