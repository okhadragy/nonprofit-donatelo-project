package com.example.nonprofit.resource_command;

import com.example.nonprofit.models.resources.Resource;
import com.example.nonprofit.models.resources.ResourceDistribution;
import com.example.nonprofit.models.users.Beneficiary;
import com.example.nonprofit.repositories.BeneficiaryRepository;
import com.example.nonprofit.repositories.ResourceDistributionRepository;
import com.example.nonprofit.repositories.ResourceRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Component
public class ResourceInventory {

    private final ResourceRepository resourceRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final ResourceDistributionRepository distributionRepository;

    public ResourceInventory(ResourceRepository resourceRepository, BeneficiaryRepository beneficiaryRepository,
                             ResourceDistributionRepository distributionRepository) {
        this.resourceRepository = resourceRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.distributionRepository = distributionRepository;
    }

    @Transactional
    public ResourceDistribution distribute(Long resourceId, Long beneficiaryId, int quantity) {
        Beneficiary beneficiary = beneficiaryRepository.findById(beneficiaryId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Beneficiary not found with id: " + beneficiaryId));
        Resource resource = changeStock(resourceId, -quantity);
        return distributionRepository.save(new ResourceDistribution(beneficiary, resource, quantity, new Date()));
    }

    @Transactional
    public void cancelDistribution(Long distributionId) {
        ResourceDistribution distribution = distributionRepository.findById(distributionId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Distribution not found with id: " + distributionId));
        changeStock(distribution.getResource().getId(), distribution.getQuantity());
        distributionRepository.delete(distribution);
    }

    @Transactional
    public Resource changeStock(Long resourceId, int delta) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Resource not found with id: " + resourceId));
        if (resource.getQuantityInStock() + delta < 0) {
            throw new ResponseStatusException(BAD_REQUEST,
                    "Not enough stock: only " + resource.getQuantityInStock() + " of " + resource.getName() + " left");
        }
        resource.setQuantityInStock(resource.getQuantityInStock() + delta);
        return resourceRepository.save(resource);
    }
}
