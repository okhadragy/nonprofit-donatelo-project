package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.services.EventRegistrationService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class UserEventRegistrationHandler {

    private final EventRegistrationService real;
    private final AccessPolicy policy;

    public UserEventRegistrationHandler(EventRegistrationService real, AccessPolicy policy) {
        this.real = real;
        this.policy = policy;
    }

    public List<EventRegistrationResponse> getAll() {
        return onlyMine(real.getAll());
    }

    public List<EventRegistrationResponse> getByEventId(Long eventId) {
        return onlyMine(real.getByEventId(eventId));
    }

    public EventRegistrationResponse getById(Long id) {
        EventRegistrationResponse registration = real.getById(id);
        policy.requireOwnerOrAdmin(registration.getUserId());
        return registration;
    }

    public EventRegistrationResponse create(EventRegistrationRequest request) {
        request.setUserId(policy.currentUser().getId());
        request.setAttendanceStatus("Registered");
        return real.create(request);
    }

    public EventRegistrationResponse update(Long id, EventRegistrationRequest request) {
        EventRegistrationResponse existing = real.getById(id);
        User me = policy.requireOwnerOrAdmin(existing.getUserId());
        request.setUserId(me.getId());
        request.setAttendanceStatus(existing.getAttendanceStatus());
        return real.update(id, request);
    }

    public EventRegistrationResponse cancel(Long id) {
        policy.requireOwnerOrAdmin(real.getById(id).getUserId());
        return real.cancel(id);
    }

    public void delete(Long id) {
        policy.requireOwnerOrAdmin(real.getById(id).getUserId());
        real.delete(id);
    }

    private List<EventRegistrationResponse> onlyMine(List<EventRegistrationResponse> all) {
        User me = policy.currentUser();
        return all.stream()
                .filter(r -> me.getId().equals(r.getUserId()))
                .collect(Collectors.toList());
    }
}
