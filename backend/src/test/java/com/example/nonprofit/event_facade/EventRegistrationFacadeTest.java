package com.example.nonprofit.event_facade;

import com.example.nonprofit.dto.EventRegistrationOverview;
import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.dto.EventRegistrationSummary;
import com.example.nonprofit.dto.EventResponse;
import com.example.nonprofit.dto.TicketResponse;
import com.example.nonprofit.services.EventRegistrationService;
import com.example.nonprofit.services.EventService;
import com.example.nonprofit.services.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class EventRegistrationFacadeTest {

    private EventService eventService;
    private TicketService ticketService;
    private EventRegistrationService registrationService;
    private EventRegistrationFacade facade;

    @BeforeEach
    void setUp() {
        eventService = mock(EventService.class);
        ticketService = mock(TicketService.class);
        registrationService = mock(EventRegistrationService.class);
        facade = new EventRegistrationFacade(eventService, ticketService, registrationService);
    }

    @Test
    void registerForEvent_coordinatesAllServices() {
        EventRegistrationRequest request = new EventRegistrationRequest();
        request.setEventId(1L);
        request.setTicketId(10L);
        request.setUserId(5L);
        request.setAttendanceStatus("Registered");

        EventResponse event = mock(EventResponse.class);
        when(event.getId()).thenReturn(1L);
        when(event.getStatus()).thenReturn("Planned");

        TicketResponse ticket = mock(TicketResponse.class);
        when(ticket.getId()).thenReturn(10L);
        when(ticket.getEventId()).thenReturn(1L);

        EventRegistrationResponse registration = mock(EventRegistrationResponse.class);
        when(registration.getId()).thenReturn(100L);

        when(eventService.getById(1L)).thenReturn(event);
        when(ticketService.getById(10L)).thenReturn(ticket);
        when(registrationService.create(request)).thenReturn(registration);

        EventRegistrationSummary summary = facade.registerForEvent(request);

        assertNotNull(summary);
        assertSame(event, summary.getEvent());
        assertSame(ticket, summary.getTicket());
        assertSame(registration, summary.getRegistration());

        verify(eventService).getById(1L);
        verify(ticketService).getById(10L);
        verify(registrationService).create(request);
    }

    @Test
    void registerForEvent_rejectsCancelledOrCompletedEvent() {
        EventRegistrationRequest request = new EventRegistrationRequest();
        request.setEventId(1L);
        request.setTicketId(10L);
        request.setUserId(5L);

        EventResponse cancelledEvent = mock(EventResponse.class);
        when(cancelledEvent.getId()).thenReturn(1L);
        when(cancelledEvent.getStatus()).thenReturn("Cancelled");
        when(eventService.getById(1L)).thenReturn(cancelledEvent);

        assertThrows(ResponseStatusException.class, () -> facade.registerForEvent(request));
        verify(registrationService, never()).create(any());

        EventResponse completedEvent = mock(EventResponse.class);
        when(completedEvent.getId()).thenReturn(1L);
        when(completedEvent.getStatus()).thenReturn("Completed");
        when(eventService.getById(1L)).thenReturn(completedEvent);

        assertThrows(ResponseStatusException.class, () -> facade.registerForEvent(request));
        verify(registrationService, never()).create(any());
    }

    @Test
    void registerForEvent_rejectsMismatchedTicket() {
        EventRegistrationRequest request = new EventRegistrationRequest();
        request.setEventId(1L);
        request.setTicketId(99L);
        request.setUserId(5L);

        EventResponse event = mock(EventResponse.class);
        when(event.getId()).thenReturn(1L);
        when(event.getStatus()).thenReturn("Planned");
        when(eventService.getById(1L)).thenReturn(event);

        TicketResponse ticket = mock(TicketResponse.class);
        when(ticket.getId()).thenReturn(99L);
        when(ticket.getEventId()).thenReturn(2L);
        when(ticketService.getById(99L)).thenReturn(ticket);

        assertThrows(ResponseStatusException.class, () -> facade.registerForEvent(request));
        verify(registrationService, never()).create(any());
    }

    @Test
    void getEventOverview_aggregatesEventTicketsAndRegistrations() {
        EventResponse event = mock(EventResponse.class);
        TicketResponse ticket = mock(TicketResponse.class);
        EventRegistrationResponse registration = mock(EventRegistrationResponse.class);

        when(eventService.getById(1L)).thenReturn(event);
        when(ticketService.getByEventId(1L)).thenReturn(List.of(ticket));
        when(registrationService.getByEventId(1L)).thenReturn(List.of(registration));

        EventRegistrationOverview overview = facade.getEventOverview(1L);

        assertSame(event, overview.getEvent());
        assertEquals(1, overview.getTickets().size());
        assertEquals(1, overview.getRegistrations().size());

        verify(eventService).getById(1L);
        verify(ticketService).getByEventId(1L);
        verify(registrationService).getByEventId(1L);
    }

    @Test
    void cancelRegistration_cancelsWhenEventNotCompleted() {
        EventRegistrationResponse registration = mock(EventRegistrationResponse.class);
        when(registration.getEventId()).thenReturn(1L);
        when(registrationService.getById(50L)).thenReturn(registration);

        EventResponse event = mock(EventResponse.class);
        when(event.getStatus()).thenReturn("Planned");
        when(eventService.getById(1L)).thenReturn(event);

        EventRegistrationResponse cancelled = mock(EventRegistrationResponse.class);
        when(registrationService.cancel(50L)).thenReturn(cancelled);

        EventRegistrationResponse result = facade.cancelRegistration(50L);

        assertSame(cancelled, result);
        verify(registrationService).cancel(50L);
    }

    @Test
    void cancelRegistration_rejectsCompletedEvent() {
        EventRegistrationResponse registration = mock(EventRegistrationResponse.class);
        when(registration.getEventId()).thenReturn(1L);
        when(registrationService.getById(50L)).thenReturn(registration);

        EventResponse event = mock(EventResponse.class);
        when(event.getStatus()).thenReturn("Completed");
        when(eventService.getById(1L)).thenReturn(event);

        assertThrows(ResponseStatusException.class, () -> facade.cancelRegistration(50L));
        verify(registrationService, never()).cancel(anyLong());
    }
}
