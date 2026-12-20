package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Primary
public class EventRegistrationServiceProxy implements EventRegistrationOperations {

    private final AdminEventRegistrationHandler adminHandler;
    private final UserEventRegistrationHandler userHandler;
    private final AccessPolicy policy;

    public EventRegistrationServiceProxy(AdminEventRegistrationHandler adminHandler,
                                         UserEventRegistrationHandler userHandler,
                                         AccessPolicy policy) {
        this.adminHandler = adminHandler;
        this.userHandler = userHandler;
        this.policy = policy;
    }

    private boolean isAdmin() {
        return policy.isAdmin(policy.currentUser());
    }

    @Override
    public List<EventRegistrationResponse> getAll() {
        return isAdmin() ? adminHandler.getAll() : userHandler.getAll();
    }

    @Override
    public List<EventRegistrationResponse> getByEventId(Long eventId) {
        return isAdmin() ? adminHandler.getByEventId(eventId) : userHandler.getByEventId(eventId);
    }

    @Override
    public EventRegistrationResponse getById(Long id) {
        return isAdmin() ? adminHandler.getById(id) : userHandler.getById(id);
    }

    @Override
    public EventRegistrationResponse create(EventRegistrationRequest request) {
        return isAdmin() ? adminHandler.create(request) : userHandler.create(request);
    }

    @Override
    public EventRegistrationResponse update(Long id, EventRegistrationRequest request) {
        return isAdmin() ? adminHandler.update(id, request) : userHandler.update(id, request);
    }

    @Override
    public EventRegistrationResponse confirm(Long id) {
        policy.requireAdmin();
        return adminHandler.confirm(id);
    }

    @Override
    public EventRegistrationResponse cancel(Long id) {
        return isAdmin() ? adminHandler.cancel(id) : userHandler.cancel(id);
    }

    @Override
    public void delete(Long id) {
        if (isAdmin()) {
            adminHandler.delete(id);
        } else {
            userHandler.delete(id);
        }
    }
}
