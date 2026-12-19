package com.example.nonprofit.services;

import com.example.nonprofit.access_proxy.DonationOperations;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.nonprofit.dto.DonationRequest;
import com.example.nonprofit.dto.DonationResponse;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.models.donations.DonationType;
import com.example.nonprofit.models.payments.TransactionType;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.DonationTypeRepository;
import com.example.nonprofit.repositories.TransactionRepository;
import com.example.nonprofit.repositories.UserRepository;
import com.example.nonprofit.document_factory.Document;
import com.example.nonprofit.document_factory.DocumentFactory;
import com.example.nonprofit.document_factory.ReceiptDocumentFactory;
import com.example.nonprofit.document_factory.TaxDocumentFactory;
import com.example.nonprofit.donation_observer.DonationSubject;
import com.example.nonprofit.donation_strategy.DonationStrategyContext;

@Service
public class DonationService implements DonationOperations {
    private final DonationRepository donationRepository;
    private final DonationTypeRepository donationTypeRepository;
    private final UserRepository userRepository;
    private final TransactionRepository paymentRepository;
    private final DonationSubject donationSubject;
    private final DonationStrategyContext donationStrategyContext;

    public DonationService(DonationRepository donationRepository,
            DonationTypeRepository donationTypeRepository,
            UserRepository userRepository,
            TransactionRepository paymentRepository,
            DonationSubject donationSubject,
            DonationStrategyContext donationStrategyContext) {
        this.donationRepository = donationRepository;
        this.donationTypeRepository = donationTypeRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.donationSubject = donationSubject;
        this.donationStrategyContext = donationStrategyContext;
    }

    public List<DonationResponse> getAll() {
        return donationRepository.findAll().stream()
                .map(DonationResponse::fromEntity).collect(Collectors.toList());
    }

    public DonationResponse getById(Long id) {
        return DonationResponse.fromEntity(findDonationOrThrow(id));
    }

    public void processDonation(String method) {
        donationStrategyContext.setStrategy(method);
        donationStrategyContext.processDonation();
    }

    public String generateDocument(Long id, String type) {
        Donation donation = findDonationOrThrow(id);
        if (donation.getStatus() != DonationStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Donation documents are available after the donation is completed");
        }
        try {
            DocumentFactory factory = getDocumentFactory(type);
            Document document = factory.createDocument(donation);
            return document.generate();
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @Transactional
    public DonationResponse create(DonationRequest request) {
        validateRequest(request);
        processDonation(request.getMethod());
        Donation donation = new Donation();
        applyRequestToEntity(request, donation);
        Donation saved = donationRepository.save(donation);
        donationSubject.setMessage("New donation pledge of " + saved.getAmount() + " created (pending confirmation)");
        return DonationResponse.fromEntity(saved);
    }

    @Transactional
    public DonationResponse update(Long id, DonationRequest request) {
        Donation existing = findDonationOrThrow(id);
        requirePending(existing, "Only pending donations can be edited");
        validateRequest(request);
        processDonation(request.getMethod());
        applyRequestToEntity(request, existing);
        return DonationResponse.fromEntity(donationRepository.save(existing));
    }

    @Transactional
    public DonationResponse cancel(Long id) {
        Donation donation = findDonationOrThrow(id);
        donation.cancel();
        return DonationResponse.fromEntity(donationRepository.save(donation));
    }

    @Transactional
    public void delete(Long id) {
        cancel(id);
    }

    @Transactional
    public void permanentlyDelete(Long id) {
        Donation donation = findDonationOrThrow(id);
        paymentRepository.findByDonationIdAndTypeOrderByCreatedAtDesc(id, TransactionType.PAYMENT)
                .forEach(payment -> paymentRepository.deleteByOriginalTransactionIdAndType(
                        payment.getId(), TransactionType.REFUND));
        paymentRepository.deleteByDonationIdAndType(id, TransactionType.PAYMENT);
        donationRepository.delete(donation);
    }

    private Donation findDonationOrThrow(Long id) {
        return donationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donation not found"));
    }

    private DocumentFactory getDocumentFactory(String type) {
        if (type == null) throw new IllegalArgumentException("Document type is required");
        if (type.equalsIgnoreCase("tax")) return TaxDocumentFactory.getInstance();
        if (type.equalsIgnoreCase("receipt")) return ReceiptDocumentFactory.getInstance();
        throw new IllegalArgumentException("Invalid document type");
    }

    private void validateRequest(DonationRequest request) {
        if (request == null || request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donation amount must be greater than zero");
        }
        if (request.getDate() == null || request.getDate().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donation date is required");
        }
        if (request.getMethod() == null || request.getMethod().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donation method is required");
        }
        String method = request.getMethod().trim().toUpperCase(Locale.ROOT);
        if (!List.of("CASH", "CARD", "CHECK").contains(method)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Method must be Cash, Card, or Check");
        }
    }

    private void applyRequestToEntity(DonationRequest request, Donation donation) {
        donation.setAmount(request.getAmount());
        donation.setMethod(request.getMethod().trim().toUpperCase(Locale.ROOT));
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            sdf.setLenient(false);
            Date date = sdf.parse(request.getDate());
            donation.setDate(date);
        } catch (ParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date format. Use yyyy-MM-dd");
        }
        if (request.getDonorId() != null) {
            User donor = userRepository.findById(request.getDonorId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Donor not found with id: " + request.getDonorId()));
            donation.setDonor(donor);
        } else {
            donation.setDonor(null);
        }
        if (request.getDonationTypeId() != null) {
            DonationType type = donationTypeRepository.findById(request.getDonationTypeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Donation type not found with id: " + request.getDonationTypeId()));
            donation.setDonationType(type);
        } else {
            donation.setDonationType(null);
        }
    }

    private void requirePending(Donation donation, String message) {
        if (donation.getStatus() != DonationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }
}





