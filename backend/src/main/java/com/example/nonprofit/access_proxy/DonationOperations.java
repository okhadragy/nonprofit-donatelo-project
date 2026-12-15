package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.DonationRequest;
import com.example.nonprofit.dto.DonationResponse;
import java.util.List;

public interface DonationOperations {
    List<DonationResponse> getAll();
    DonationResponse getById(Long id);
    String generateDocument(Long id, String type);
    DonationResponse create(DonationRequest request);
    DonationResponse update(Long id, DonationRequest request);
    DonationResponse cancel(Long id);
    void delete(Long id);
    void permanentlyDelete(Long id);
}
