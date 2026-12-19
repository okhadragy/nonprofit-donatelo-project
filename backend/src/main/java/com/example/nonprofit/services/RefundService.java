package com.example.nonprofit.services;

import com.example.nonprofit.access_proxy.RefundOperations;

import com.example.nonprofit.dto.RefundConfirmationRequest;
import com.example.nonprofit.dto.TransactionResponse;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.models.payments.Transaction;
import com.example.nonprofit.models.payments.TransactionStatus;
import com.example.nonprofit.models.payments.TransactionType;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RefundService implements RefundOperations {
    private final TransactionRepository transactionRepository;
    private final DonationRepository donationRepository;

    public RefundService(TransactionRepository transactionRepository, DonationRepository donationRepository) {
        this.transactionRepository = transactionRepository;
        this.donationRepository = donationRepository;
    }

    @Transactional
    public TransactionResponse startFullRefund(Long paymentId) {
        Transaction payment = findPayment(paymentId);
        Donation donation = payment.getDonation();
        if (payment.getStatus() != TransactionStatus.SUCCEEDED
                || donation.getStatus() != DonationStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only a successful payment for a completed donation can be refunded");
        }
        if (transactionRepository.existsByOriginalTransactionIdAndTypeAndStatusIn(paymentId,
                TransactionType.REFUND, List.of(TransactionStatus.PENDING, TransactionStatus.SUCCEEDED))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This payment already has a pending or successful full refund");
        }
        return TransactionResponse.fromEntity(transactionRepository.save(new Transaction(payment)));
    }

    @Transactional
    public TransactionResponse confirmRefund(Long refundId, RefundConfirmationRequest request) {
        Transaction refund = findRefund(refundId);
        if (refund.getStatus() != TransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only pending refunds can be confirmed");
        }
        if (request == null || (request.getStatus() != TransactionStatus.SUCCEEDED
                && request.getStatus() != TransactionStatus.FAILED)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Refund confirmation must be Succeeded or Failed");
        }
        String reason = request.getFailureReason();
        if (request.getStatus() == TransactionStatus.FAILED && (reason == null || reason.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A failure reason is required for a failed refund");
        }
        if (reason != null && reason.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failure details are too long");
        }

        if (request.getStatus() == TransactionStatus.FAILED) {
            refund.failRefund(reason.trim());
        } else {
            refund.succeed(null);
        }
        transactionRepository.save(refund);

        Donation donation = refund.getDonation();
        if (request.getStatus() == TransactionStatus.SUCCEEDED && allSuccessfulPaymentsRefunded(donation)) {
            donation.refund();
            donationRepository.save(donation);
        }
        return TransactionResponse.fromEntity(refund);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAllRefunds() {
        return transactionRepository.findAllByTypeOrderByCreatedAtDesc(TransactionType.REFUND).stream()
                .map(TransactionResponse::fromEntity).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getRefundsForPayment(Long paymentId) {
        findPayment(paymentId);
        return transactionRepository.findByOriginalTransactionIdAndTypeOrderByCreatedAtDesc(
                paymentId, TransactionType.REFUND).stream()
                .map(TransactionResponse::fromEntity).collect(Collectors.toList());
    }

    private boolean allSuccessfulPaymentsRefunded(Donation donation) {
        List<Transaction> successfulPayments = transactionRepository.findByDonationIdAndTypeOrderByCreatedAtDesc(
                donation.getId(), TransactionType.PAYMENT).stream()
                .filter(payment -> payment.getStatus() == TransactionStatus.SUCCEEDED)
                .collect(Collectors.toList());
        return !successfulPayments.isEmpty() && successfulPayments.stream().allMatch(payment ->
                transactionRepository.findByOriginalTransactionIdAndTypeOrderByCreatedAtDesc(
                                payment.getId(), TransactionType.REFUND).stream()
                        .anyMatch(refund -> refund.getStatus() == TransactionStatus.SUCCEEDED
                                && refund.getAmount().compareTo(payment.getAmount()) == 0));
    }

    private Transaction findPayment(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (transaction.getType() != TransactionType.PAYMENT) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found");
        }
        return transaction;
    }

    private Transaction findRefund(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Refund not found"));
        if (transaction.getType() != TransactionType.REFUND) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Refund not found");
        }
        return transaction;
    }
}
