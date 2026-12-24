package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.DonationRequest;
import com.example.nonprofit.dto.DonationResponse;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.services.DonationService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class UserDonationHandler {

    private final DonationService real;
    private final AccessPolicy policy;

    public UserDonationHandler(DonationService real, AccessPolicy policy) {
        this.real = real;
        this.policy = policy;
    }

    public List<DonationResponse> getAll() {
        User me = policy.currentUser();
        return real.getAll().stream()
                .filter(d -> me.getId().equals(d.getDonorId()))
                .collect(Collectors.toList());
    }

    public DonationResponse getById(Long id) {
        DonationResponse donation = real.getById(id);
        policy.requireOwnerOrAdmin(donation.getDonorId());
        return donation;
    }

    public String generateDocument(Long id, String type) {
        policy.requireOwnerOrAdmin(real.getById(id).getDonorId());
        return real.generateDocument(id, type);
    }

    public DonationResponse create(DonationRequest request) {
        User me = policy.requireRole("DONOR", "VOLUNTEER");
        request.setDonorId(me.getId());
        return real.create(request);
    }

    public DonationResponse update(Long id, DonationRequest request) {
        User me = policy.requireOwnerOrAdmin(real.getById(id).getDonorId());
        request.setDonorId(me.getId());
        return real.update(id, request);
    }

    public DonationResponse cancel(Long id) {
        policy.requireOwnerOrAdmin(real.getById(id).getDonorId());
        return real.cancel(id);
    }

    public void delete(Long id) {
        policy.requireOwnerOrAdmin(real.getById(id).getDonorId());
        real.delete(id);
    }

}
