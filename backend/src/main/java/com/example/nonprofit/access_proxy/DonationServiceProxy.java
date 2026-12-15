package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.DonationRequest;
import com.example.nonprofit.dto.DonationResponse;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Primary
public class DonationServiceProxy implements DonationOperations {

    private final AdminDonationHandler adminHandler;
    private final UserDonationHandler userHandler;
    private final AccessPolicy policy;

    public DonationServiceProxy(AdminDonationHandler adminHandler,
                                UserDonationHandler userHandler,
                                AccessPolicy policy) {
        this.adminHandler = adminHandler;
        this.userHandler = userHandler;
        this.policy = policy;
    }

    private boolean isAdmin() {
        return policy.isAdmin(policy.currentUser());
    }

    @Override
    public List<DonationResponse> getAll() {
        return isAdmin() ? adminHandler.getAll() : userHandler.getAll();
    }

    @Override
    public DonationResponse getById(Long id) {
        return isAdmin() ? adminHandler.getById(id) : userHandler.getById(id);
    }

    @Override
    public String generateDocument(Long id, String type) {
        return isAdmin() ? adminHandler.generateDocument(id, type) : userHandler.generateDocument(id, type);
    }

    @Override
    public DonationResponse create(DonationRequest request) {
        return isAdmin() ? adminHandler.create(request) : userHandler.create(request);
    }

    @Override
    public DonationResponse update(Long id, DonationRequest request) {
        return isAdmin() ? adminHandler.update(id, request) : userHandler.update(id, request);
    }

    @Override
    public DonationResponse cancel(Long id) {
        return isAdmin() ? adminHandler.cancel(id) : userHandler.cancel(id);
    }

    @Override
    public void delete(Long id) {
        if (isAdmin()) {
            adminHandler.delete(id);
        } else {
            userHandler.delete(id);
        }
    }

    @Override
    public void permanentlyDelete(Long id) {
        policy.requireAdmin();
        adminHandler.permanentlyDelete(id);
    }
}
