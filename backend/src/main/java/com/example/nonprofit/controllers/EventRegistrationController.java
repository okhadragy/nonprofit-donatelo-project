package com.example.nonprofit.controllers;

import com.example.nonprofit.access_proxy.EventRegistrationOperations;

import com.example.nonprofit.dto.EventRegistrationOverview;
import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.dto.EventRegistrationSummary;
import com.example.nonprofit.event_facade.EventRegistrationFacade;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/event-registrations")
public class EventRegistrationController {

    private final EventRegistrationOperations service;
    private final EventRegistrationFacade facade;

    public EventRegistrationController(
            EventRegistrationOperations service,
            EventRegistrationFacade facade) {
        this.service = service;
        this.facade = facade;
    }

    @GetMapping
    public List<EventRegistrationResponse> getAll(@RequestParam(required = false) Long eventId) {
        if (eventId != null) {
            return service.getByEventId(eventId);
        }
        return service.getAll();
    }

    @GetMapping("/{id}")
    public EventRegistrationResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/event/{eventId}")
    public List<EventRegistrationResponse> getByEventId(@PathVariable Long eventId) {
        return service.getByEventId(eventId);
    }

    @GetMapping("/overview/{eventId}")
    public EventRegistrationOverview getEventOverview(@PathVariable Long eventId) {
        return facade.getEventOverview(eventId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventRegistrationResponse create(@RequestBody EventRegistrationRequest request) {
        return facade.registerForEvent(request).getRegistration();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public EventRegistrationSummary register(@RequestBody EventRegistrationRequest request) {
        return facade.registerForEvent(request);
    }

    @PutMapping("/{id}")
    public EventRegistrationResponse update(
            @PathVariable Long id,
            @RequestBody EventRegistrationRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/confirm")
    public EventRegistrationResponse confirm(@PathVariable Long id) {
        return service.confirm(id);
    }

    @PostMapping("/{id}/cancel")
    public EventRegistrationResponse cancel(@PathVariable Long id) {
        return facade.cancelRegistration(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
