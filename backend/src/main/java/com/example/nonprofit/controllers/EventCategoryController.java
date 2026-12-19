package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.AccessPolicy;
import com.example.nonprofit.models.events.EventCategory;
import com.example.nonprofit.services.EventCategoryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/event-categories")
public class EventCategoryController {
    private final AccessPolicy policy;

    private final EventCategoryService service;

    public EventCategoryController(EventCategoryService service, AccessPolicy policy) {
        this.policy = policy;
        this.service = service;
    }

    @GetMapping
    public List<EventCategory> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public EventCategory getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventCategory create(@RequestBody EventCategory category) {
        policy.requireAdmin();
        return service.create(category);
    }

    @PutMapping("/{id}")
    public EventCategory update(
            @PathVariable Long id,
            @RequestBody EventCategory category) {
        policy.requireAdmin();
        return service.update(id, category);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        policy.requireAdmin();
        service.delete(id);
    }
}
