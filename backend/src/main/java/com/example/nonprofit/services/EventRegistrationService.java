package com.example.nonprofit.services;

import com.example.nonprofit.access_proxy.EventRegistrationOperations;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.models.events.Event;
import com.example.nonprofit.models.events.EventRegistration;
import com.example.nonprofit.models.events.Ticket;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.repositories.EventRegistrationRepository;
import com.example.nonprofit.repositories.EventRepository;
import com.example.nonprofit.repositories.TicketRepository;
import com.example.nonprofit.repositories.UserRepository;

@Service
public class EventRegistrationService implements EventRegistrationOperations {

    private final EventRegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    public EventRegistrationService(
            EventRegistrationRepository registrationRepository,
            EventRepository eventRepository,
            TicketRepository ticketRepository,
            UserRepository userRepository) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    public List<EventRegistrationResponse> getAll() {
        return registrationRepository.findAll().stream()
                .map(this::syncAttendanceIfEventPassed)
                .map(EventRegistrationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<EventRegistrationResponse> getByEventId(Long eventId) {
        return registrationRepository.findByEventId(eventId).stream()
                .map(this::syncAttendanceIfEventPassed)
                .map(EventRegistrationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public EventRegistrationResponse getById(Long id) {
        EventRegistration registration = syncAttendanceIfEventPassed(findOrThrow(id));
        return EventRegistrationResponse.fromEntity(registration);
    }

    public EventRegistrationResponse create(EventRegistrationRequest request) {
        validateRequest(request);

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Event not found with id: " + request.getEventId()));

        Ticket ticket = resolveTicket(request.getTicketId(), event);

        EventRegistration registration = new EventRegistration();
        registration.setUser(resolveUser(request.getUserId()));
        registration.setAttendanceStatus("Registered");
        registration.setEvent(event);
        registration.setTicket(ticket);

        EventRegistration saved = registrationRepository.save(registration);
        return EventRegistrationResponse.fromEntity(saved);
    }

    public EventRegistrationResponse update(Long id, EventRegistrationRequest request) {
        EventRegistration existing = syncAttendanceIfEventPassed(findOrThrow(id));
        if ("Attended".equalsIgnoreCase(existing.getAttendanceStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Attended registrations are locked and cannot be edited");
        }
        if ("Cancelled".equalsIgnoreCase(existing.getAttendanceStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Cancelled registrations cannot be edited");
        }
        validateRequest(request);

        existing.setUser(resolveUser(request.getUserId()));
        existing.setAttendanceStatus(
                request.getAttendanceStatus() != null ? request.getAttendanceStatus() : existing.getAttendanceStatus());

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Event not found with id: " + request.getEventId()));
        existing.setEvent(event);
        existing.setTicket(resolveTicket(request.getTicketId(), event));

        EventRegistration saved = registrationRepository.save(existing);
        return EventRegistrationResponse.fromEntity(saved);
    }

    public EventRegistrationResponse confirm(Long id) {
        EventRegistration existing = syncAttendanceIfEventPassed(findOrThrow(id));
        if ("Attended".equalsIgnoreCase(existing.getAttendanceStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Attended registrations are locked and cannot be modified");
        }
        if ("Cancelled".equalsIgnoreCase(existing.getAttendanceStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Cancelled registrations cannot be confirmed");
        }
        if ("Confirmed".equalsIgnoreCase(existing.getAttendanceStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Registration is already confirmed");
        }
        if (isEventDatePassed(existing.getEvent())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Cannot confirm registration after the event date has passed");
        }
        existing.setAttendanceStatus("Confirmed");
        EventRegistration saved = registrationRepository.save(existing);
        return EventRegistrationResponse.fromEntity(saved);
    }

    public EventRegistrationResponse cancel(Long id) {
        EventRegistration existing = syncAttendanceIfEventPassed(findOrThrow(id));
        if ("Attended".equalsIgnoreCase(existing.getAttendanceStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Attended registrations are locked and cannot be cancelled");
        }
        if ("Cancelled".equalsIgnoreCase(existing.getAttendanceStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Registration is already cancelled");
        }
        if (!isBeforeEventDate(existing.getEvent())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Registrations can only be cancelled before the event date");
        }
        existing.setAttendanceStatus("Cancelled");
        EventRegistration saved = registrationRepository.save(existing);
        return EventRegistrationResponse.fromEntity(saved);
    }

    public void delete(Long id) {
        EventRegistration existing = findOrThrow(id);
        registrationRepository.delete(existing);
    }

    private LocalDate toLocalDate(Event event) {
        if (event == null || event.getDate() == null) {
            return null;
        }
        return Instant.ofEpochMilli(event.getDate().getTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    private boolean isEventDatePassed(Event event) {
        LocalDate eventDate = toLocalDate(event);
        return eventDate != null && LocalDate.now().isAfter(eventDate);
    }

    private boolean isBeforeEventDate(Event event) {
        LocalDate eventDate = toLocalDate(event);
        return eventDate != null && LocalDate.now().isBefore(eventDate);
    }

    private EventRegistration syncAttendanceIfEventPassed(EventRegistration registration) {
        if ("Confirmed".equalsIgnoreCase(registration.getAttendanceStatus())
                && isEventDatePassed(registration.getEvent())) {
            registration.setAttendanceStatus("Attended");
            return registrationRepository.save(registration);
        }
        return registration;
    }

    private EventRegistration findOrThrow(Long id) {
        return registrationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event registration not found"));
    }

    /** The attendee must be an existing user. */
    private User resolveUser(Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "User is required");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "User not found with id: " + userId));
    }

    /** A ticket is required and must belong to the registration's event. */
    private Ticket resolveTicket(Long ticketId, Event event) {
        if (ticketId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Ticket is required");
        }
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Ticket not found with id: " + ticketId));
        if (ticket.getEvent() == null || !ticket.getEvent().getId().equals(event.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ticket does not belong to the selected event");
        }
        return ticket;
    }

    private void validateRequest(EventRegistrationRequest request) {
        if (request.getEventId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Event ID is required");
        }
    }
}
