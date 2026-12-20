package com.example.nonprofit.access_proxy;

import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import java.util.List;

public interface EventRegistrationOperations {
    List<EventRegistrationResponse> getAll();
    List<EventRegistrationResponse> getByEventId(Long eventId);
    EventRegistrationResponse getById(Long id);
    EventRegistrationResponse create(EventRegistrationRequest request);
    EventRegistrationResponse update(Long id, EventRegistrationRequest request);
    EventRegistrationResponse confirm(Long id);
    EventRegistrationResponse cancel(Long id);
    void delete(Long id);
}
