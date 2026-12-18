package com.example.nonprofit.services;

import com.example.nonprofit.dto.ResourceCommandHistoryResponse;
import com.example.nonprofit.dto.ResourceDistributionResponse;
import com.example.nonprofit.dto.ResourceRequest;
import com.example.nonprofit.dto.ResourceResponse;
import com.example.nonprofit.models.resources.Resource;
import com.example.nonprofit.models.resources.ResourceCategory;
import com.example.nonprofit.models.resources.ResourceDistribution;
import com.example.nonprofit.models.users.Beneficiary;
import com.example.nonprofit.repositories.BeneficiaryRepository;
import com.example.nonprofit.repositories.ResourceCategoryRepository;
import com.example.nonprofit.repositories.ResourceDistributionRepository;
import com.example.nonprofit.repositories.ResourceRepository;
import com.example.nonprofit.resource_command.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/**
 * Resource management. For distribute / restock / undo it is the Command Pattern's Client:
 * it creates each command with its receiver (ResourceInventory) and gives it to the invoker.
 */
@Service
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final ResourceCategoryRepository categoryRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final ResourceDistributionRepository distributionRepository;
    private final ResourceInventory inventory;     // receiver
    private final ResourceCommandInvoker invoker;  // invoker

    public ResourceService(ResourceRepository resourceRepository, ResourceCategoryRepository categoryRepository,
                           BeneficiaryRepository beneficiaryRepository, ResourceDistributionRepository distributionRepository,
                           ResourceInventory inventory, ResourceCommandInvoker invoker) {
        this.resourceRepository = resourceRepository;
        this.categoryRepository = categoryRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.distributionRepository = distributionRepository;
        this.inventory = inventory;
        this.invoker = invoker;
    }

    public List<ResourceResponse> getAll() {
        return resourceRepository.findAll().stream()
                .sorted(Comparator.comparing(Resource::getId))
                .map(ResourceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public ResourceResponse create(ResourceRequest request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "Resource name is required");
        }
        ResourceCategory category = resolveCategory(request);
        if (category == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Valid resource category is required");
        }
        int stock = request.getQuantityInStock() != null ? request.getQuantityInStock() : 0;
        if (stock < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "Initial stock cannot be negative");
        }
        Resource resource = new Resource(request.getName(), request.getDescription(), category, stock);
        return ResourceResponse.fromEntity(resourceRepository.save(resource));
    }

    // ---------------- Command Pattern: Client ----------------

    public ResourceDistribution distribute(Long resourceId, Long beneficiaryId, int quantity) {
        Resource resource = findResource(resourceId);
        Beneficiary beneficiary = beneficiaryRepository.findById(beneficiaryId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Beneficiary not found with id: " + beneficiaryId));
        DistributeResourceCommand command = new DistributeResourceCommand(inventory, resourceId, beneficiaryId,
                requirePositive(quantity),
                "Distribute " + quantity + " x " + resource.getName() + " to " + beneficiary.getName());
        run(command);
        return command.getDistribution();
    }

    public ResourceResponse restock(Long resourceId, int quantity) {
        run(restockCommand(findResource(resourceId), quantity));
        return ResourceResponse.fromEntity(findResource(resourceId));
    }

    /** Restocks every resource below the threshold as one MacroCommand (one undo reverses all). */
    public List<ResourceResponse> restockLowStock(int threshold, int quantity) {
        Command[] restocks = resourceRepository.findAll().stream()
                .filter(r -> r.getQuantityInStock() < threshold)
                .sorted(Comparator.comparing(Resource::getId))
                .map(r -> restockCommand(r, quantity))
                .toArray(Command[]::new);
        if (restocks.length == 0) {
            throw new ResponseStatusException(BAD_REQUEST, "No resources are below " + threshold + " units");
        }
        run(new MacroCommand(restocks));
        return getAll();
    }

    public ResourceCommandHistoryResponse undoLast() {
        invoker.undoButtonWasPushed();
        return invoker.getHistory();
    }

    public ResourceCommandHistoryResponse getCommandHistory() {
        return invoker.getHistory();
    }

    private Command restockCommand(Resource resource, int quantity) {
        return new RestockResourceCommand(inventory, resource.getId(), requirePositive(quantity),
                "Restock " + quantity + " x " + resource.getName());
    }

    private void run(Command command) {
        synchronized (invoker) { // setCommand + pressButton together, so no other request slips in between
            invoker.setCommand(command);
            invoker.pressButton();
        }
    }

    private static int requirePositive(int quantity) {
        if (quantity < 1) throw new ResponseStatusException(BAD_REQUEST, "Quantity must be at least 1");
        return quantity;
    }

    // ---------------------------------------------------------

    public List<ResourceDistributionResponse> getAllDistributions() {
        return distributionRepository.findAllByOrderByDistributionDateDesc().stream()
                .map(ResourceDistributionResponse::fromEntity)
                .collect(Collectors.toList());
    }

    private Resource findResource(Long resourceId) {
        return resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Resource not found with id: " + resourceId));
    }

    private ResourceCategory resolveCategory(ResourceRequest request) {
        if (request.getCategoryId() != null) {
            return categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResponseStatusException(
                            BAD_REQUEST, "Resource category not found with id: " + request.getCategoryId()));
        }
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            return categoryRepository.findByNameIgnoreCase(request.getCategory().trim()).orElse(null);
        }
        return null;
    }
}
