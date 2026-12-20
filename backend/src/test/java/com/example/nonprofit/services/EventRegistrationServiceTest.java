package com.example.nonprofit.services;

import com.example.nonprofit.dto.EventRegistrationRequest;
import com.example.nonprofit.dto.EventRegistrationResponse;
import com.example.nonprofit.models.events.Event;
import com.example.nonprofit.models.events.EventRegistration;
import com.example.nonprofit.models.events.Ticket;
import com.example.nonprofit.models.users.Donor;
import com.example.nonprofit.models.users.User;
import com.example.nonprofit.repositories.EventRegistrationRepository;
import com.example.nonprofit.repositories.EventRepository;
import com.example.nonprofit.repositories.TicketRepository;
import com.example.nonprofit.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EventRegistrationServiceTest {

    private EventRegistrationRepository registrationRepository;
    private EventRepository eventRepository;
    private TicketRepository ticketRepository;
    private UserRepository userRepository;
    private EventRegistrationService service;

    @BeforeEach
    void setUp() {
        registrationRepository = mock(EventRegistrationRepository.class);
        eventRepository = mock(EventRepository.class);
        ticketRepository = mock(TicketRepository.class);
        userRepository = mock(UserRepository.class);
        service = new EventRegistrationService(
                registrationRepository, eventRepository, ticketRepository, userRepository);
        when(registrationRepository.save(any(EventRegistration.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    private static void setId(Object target, Class<?> owner, long id) throws Exception {
        Field field = owner.getDeclaredField("id");
        field.setAccessible(true);
        field.set(target, id);
    }

    private static Date toDate(LocalDate localDate) {
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private Event makeEvent(long id, LocalDate date) throws Exception {
        Event event = new Event("Sample Event", toDate(date), "Cairo", "Planned", null);
        setId(event, Event.class, id);
        return event;
    }

    private Ticket makeTicket(long id, Event event) throws Exception {
        Ticket ticket = new Ticket("Standard", BigDecimal.TEN, event);
        setId(ticket, Ticket.class, id);
        return ticket;
    }

    private User makeUser(long id) throws Exception {
        User user = new Donor("Ahmed", "a@example.com", "ahmed", "pw");
        setId(user, User.class, id);
        return user;
    }

    @Test
    void createAlwaysSetsStatusToRegistered() throws Exception {
        Event event = makeEvent(1L, LocalDate.now().plusDays(5));
        Ticket ticket = makeTicket(10L, event);
        User user = makeUser(2L);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        EventRegistrationRequest req = new EventRegistrationRequest();
        req.setEventId(1L);
        req.setTicketId(10L);
        req.setUserId(2L);
        req.setAttendanceStatus("Attended");

        EventRegistrationResponse resp = service.create(req);

        assertEquals("Registered", resp.getAttendanceStatus());
    }

    @Test
    void confirmChangesRegisteredToConfirmed() throws Exception {
        Event event = makeEvent(1L, LocalDate.now().plusDays(5));
        Ticket ticket = makeTicket(10L, event);
        User user = makeUser(2L);
        EventRegistration reg = new EventRegistration(user, "Registered", event, ticket);
        setId(reg, EventRegistration.class, 50L);

        when(registrationRepository.findById(50L)).thenReturn(Optional.of(reg));

        EventRegistrationResponse resp = service.confirm(50L);

        assertEquals("Confirmed", resp.getAttendanceStatus());
        verify(registrationRepository).save(reg);
    }

    @Test
    void confirmedRegistrationTransitionsToAttendedWhenEventPassedAndIsLocked() throws Exception {
        Event pastEvent = makeEvent(1L, LocalDate.now().minusDays(2));
        Ticket ticket = makeTicket(10L, pastEvent);
        User user = makeUser(2L);
        EventRegistration reg = new EventRegistration(user, "Confirmed", pastEvent, ticket);
        setId(reg, EventRegistration.class, 51L);

        when(registrationRepository.findById(51L)).thenReturn(Optional.of(reg));

        EventRegistrationResponse resp = service.getById(51L);
        assertEquals("Attended", resp.getAttendanceStatus());
        verify(registrationRepository).save(reg);

        EventRegistrationRequest editReq = new EventRegistrationRequest();
        editReq.setEventId(1L);
        editReq.setTicketId(10L);
        editReq.setUserId(2L);
        editReq.setAttendanceStatus("Registered");

        assertThrows(ResponseStatusException.class, () -> service.update(51L, editReq));
    }

    @Test
    void cancelBeforeEventDateSetsStatusToCancelledWithoutDeleting() throws Exception {
        Event futureEvent = makeEvent(1L, LocalDate.now().plusDays(3));
        Ticket ticket = makeTicket(10L, futureEvent);
        User user = makeUser(2L);
        EventRegistration reg = new EventRegistration(user, "Confirmed", futureEvent, ticket);
        setId(reg, EventRegistration.class, 52L);

        when(registrationRepository.findById(52L)).thenReturn(Optional.of(reg));

        EventRegistrationResponse resp = service.cancel(52L);

        assertEquals("Cancelled", resp.getAttendanceStatus());
        verify(registrationRepository).save(reg);
        verify(registrationRepository, never()).delete(any());
    }

    @Test
    void cancelOnOrAfterEventDateIsRejected() throws Exception {
        Event todayEvent = makeEvent(1L, LocalDate.now());
        Ticket ticket = makeTicket(10L, todayEvent);
        User user = makeUser(2L);
        EventRegistration reg = new EventRegistration(user, "Registered", todayEvent, ticket);
        setId(reg, EventRegistration.class, 53L);

        when(registrationRepository.findById(53L)).thenReturn(Optional.of(reg));

        assertThrows(ResponseStatusException.class, () -> service.cancel(53L));
        verify(registrationRepository, never()).save(any());
        verify(registrationRepository, never()).delete(any());
    }
}
