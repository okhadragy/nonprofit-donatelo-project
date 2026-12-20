package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.services.EventRegistrationService;
import org.springframework.security.access.AccessDeniedException;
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
        throw new AccessDeniedException("Admins cannot register on behalf of a user");
    }

    public EventRegistrationResponse update(Long id, EventRegistrationRequest request) {
        return real.update(id, request);
    }

    public EventRegistrationResponse confirm(Long id) {
        return real.confirm(id);
    }

    public EventRegistrationResponse cancel(Long id) {
        return real.cancel(id);
    }

    public void delete(Long id) {
        real.delete(id);
    }
}
