package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.DonationRequest;
import com.example.nonprofit.dto.DonationResponse;
import com.example.nonprofit.services.DonationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AdminDonationHandler {

    private final DonationService real;

    public AdminDonationHandler(DonationService real) {
        this.real = real;
    }

    public List<DonationResponse> getAll() {
        return real.getAll();
    }

    public DonationResponse getById(Long id) {
        return real.getById(id);
    }

    public String generateDocument(Long id, String type) {
        return real.generateDocument(id, type);
    }

    public DonationResponse create(DonationRequest request) {
        throw new AccessDeniedException("Admins cannot create donations");
    }

    public DonationResponse update(Long id, DonationRequest request) {
        return real.update(id, request);
    }

    public DonationResponse cancel(Long id) {
        return real.cancel(id);
    }

    public void delete(Long id) {
        real.delete(id);
    }

    public void permanentlyDelete(Long id) {
        real.permanentlyDelete(id);
    }
}
