package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.services.EventRegistrationService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AdminEventRegistrationHandler {

    private final EventRegistrationService real;

    public AdminEventRegistrationHandler(EventRegistrationService real) {
        this.real = real;
    }

    public List<EventRegistrationResponse> getAll() {
        return real.getAll();
    }

    public List<EventRegistrationResponse> getByEventId(Long eventId) {
        return real.getByEventId(eventId);
    }

    public EventRegistrationResponse getById(Long id) {
        return real.getById(id);
    }

    public EventRegistrationResponse create(EventRegistrationRequest request) {
        return real.create(request);
    }

    public EventRegistrationResponse update(Long id, EventRegistrationRequest request) {
        return real.update(id, request);
    }

    public void delete(Long id) {
        real.delete(id);
    }
}
