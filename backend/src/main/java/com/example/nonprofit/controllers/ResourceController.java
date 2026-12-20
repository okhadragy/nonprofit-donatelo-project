package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.dto.ResourceCommandHistoryResponse;
import com.example.nonprofit.dto.ResourceDistributionResponse;
import com.example.nonprofit.dto.ResourceRequest;
import com.example.nonprofit.dto.ResourceResponse;
import com.example.nonprofit.services.ResourceService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private final AccessPolicy policy;

    /**
     * Body for distribute / restock / restock-low-stock (unused fields stay null).
     */
    public record CommandRequest(Long resourceId, Long beneficiaryId, Integer quantity, Integer threshold) {
    }

    private final ResourceService service;

    public ResourceController(ResourceService service, AccessPolicy policy) {
        this.policy = policy;
        this.service = service;
    }

    @GetMapping
    public List<ResourceResponse> getAll() {
        policy.requireAdmin();
        return service.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse create(@RequestBody ResourceRequest request) {
        policy.requireAdmin();
        return service.create(request);
    }

    @PostMapping("/distribute")
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceDistributionResponse distribute(@RequestBody CommandRequest body) {
        policy.requireAdmin();
        if (body.resourceId() == null || body.beneficiaryId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Both resourceId and beneficiaryId are required");
        }
        int quantity = body.quantity() != null ? body.quantity() : 1;
        return ResourceDistributionResponse
                .fromEntity(service.distribute(body.resourceId(), body.beneficiaryId(), quantity));
    }

    @PostMapping("/{id}/restock")
    public ResourceResponse restock(@PathVariable Long id, @RequestBody CommandRequest body) {
        policy.requireAdmin();
        return service.restock(id, body.quantity() != null ? body.quantity() : 0);
    }

    @PostMapping("/restock-low-stock")
    public List<ResourceResponse> restockLowStock(@RequestBody CommandRequest body) {
        policy.requireAdmin();
        int threshold = body.threshold() != null ? body.threshold() : 5;
        return service.restockLowStock(threshold, body.quantity() != null ? body.quantity() : 0);
    }

    @PostMapping("/commands/undo")
    public ResourceCommandHistoryResponse undoLastCommand() {
        policy.requireAdmin();
        return service.undoLast();
    }

    @GetMapping("/commands")
    public ResourceCommandHistoryResponse getCommandHistory() {
        policy.requireAdmin();
        return service.getCommandHistory();
    }

    @GetMapping("/distributions")
    public List<ResourceDistributionResponse> getDistributions() {
        policy.requireAdmin();
        return service.getAllDistributions();
    }
}
