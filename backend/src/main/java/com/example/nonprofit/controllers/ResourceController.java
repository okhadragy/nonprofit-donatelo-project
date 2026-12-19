package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.dto.ResourceCommandHistoryResponse;
import com.example.nonprofit.dto.ResourceDistributionResponse;
import com.example.nonprofit.dto.ResourceRequest;
import com.example.nonprofit.dto.ResourceResponse;
import com.example.nonprofit.services.ResourceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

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
        return service.restock(id, body.quantity() != null ? body.quantity() : 0);
    }

    @PostMapping("/restock-low-stock")
    public List<ResourceResponse> restockLowStock(@RequestBody CommandRequest body) {
        int threshold = body.threshold() != null ? body.threshold() : 5;
        return service.restockLowStock(threshold, body.quantity() != null ? body.quantity() : 0);
    }

    @PostMapping("/commands/undo")
    public ResourceCommandHistoryResponse undoLastCommand() {
        return service.undoLast();
    }

    @GetMapping("/commands")
    public ResourceCommandHistoryResponse getCommandHistory() {
        return service.getCommandHistory();
    }

    @GetMapping("/distributions")
    public List<ResourceDistributionResponse> getDistributions() {
        policy.requireAdmin();
        return service.getAllDistributions();
    }

    /**
     * Send errors such as "Not enough stock" back as JSON with their real status,
     * so the page can show them.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatus(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("status", ex.getStatusCode().value(), "message", String.valueOf(ex.getReason())));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleBadBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(Map.of("status", 400, "message", "Invalid request body"));
    }
}
