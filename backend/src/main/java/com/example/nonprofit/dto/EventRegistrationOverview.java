package com.example.nonprofit.dto;

import java.util.List;

public class EventRegistrationOverview {

    private EventResponse event;
    private List<TicketResponse> tickets;
    private List<EventRegistrationResponse> registrations;

    public EventRegistrationOverview() {
    }

    public EventRegistrationOverview(
            EventResponse event,
            List<TicketResponse> tickets,
            List<EventRegistrationResponse> registrations) {
        this.event = event;
        this.tickets = tickets;
        this.registrations = registrations;
    }

    public EventResponse getEvent() {
        return event;
    }

    public List<TicketResponse> getTickets() {
        return tickets;
    }

    public List<EventRegistrationResponse> getRegistrations() {
        return registrations;
    }
}
