package com.example.nonprofit.event_facade;

import com.example.nonprofit.dto.EventRegistrationOverview;
import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.dto.EventRegistrationSummary;
import com.example.nonprofit.dto.EventResponse;
import com.example.nonprofit.dto.TicketResponse;
import com.example.nonprofit.access_proxy.EventRegistrationOperations;
import com.example.nonprofit.services.EventService;
import com.example.nonprofit.services.TicketService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class EventRegistrationFacade {

    private final EventService eventService;
    private final TicketService ticketService;
    private final EventRegistrationOperations registrationService;

    public EventRegistrationFacade(
            EventService eventService,
            TicketService ticketService,
            EventRegistrationOperations registrationService) {
        this.eventService = eventService;
        this.ticketService = ticketService;
        this.registrationService = registrationService;
    }

    public EventRegistrationSummary registerForEvent(EventRegistrationRequest request) {
        if (request == null || request.getEventId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event ID is required");
        }
        if (request.getTicketId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ticket ID is required");
        }

        EventResponse event = eventService.getById(request.getEventId());
        if (event.getStatus() != null
                && (event.getStatus().equalsIgnoreCase("Cancelled")
                        || event.getStatus().equalsIgnoreCase("Completed"))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Registration is closed for this event");
        }

        TicketResponse ticket = ticketService.getById(request.getTicketId());
        if (ticket.getEventId() == null || !ticket.getEventId().equals(event.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selected ticket does not belong to this event");
        }

        EventRegistrationResponse registration = registrationService.create(request);
        return new EventRegistrationSummary(registration, event, ticket);
    }

    public EventRegistrationOverview getEventOverview(Long eventId) {
        EventResponse event = eventService.getById(eventId);
        List<TicketResponse> tickets = ticketService.getByEventId(eventId);
        List<EventRegistrationResponse> registrations = registrationService.getByEventId(eventId);
        return new EventRegistrationOverview(event, tickets, registrations);
    }

    public EventRegistrationResponse cancelRegistration(Long registrationId) {
        EventRegistrationResponse registration = registrationService.getById(registrationId);
        if (registration.getEventId() != null) {
            EventResponse event = eventService.getById(registration.getEventId());
            if (event.getStatus() != null && event.getStatus().equalsIgnoreCase("Completed")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Cannot cancel registration for a completed event");
            }
        }
        return registrationService.cancel(registrationId);
    }
}
