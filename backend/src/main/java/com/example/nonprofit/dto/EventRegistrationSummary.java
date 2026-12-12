package com.example.nonprofit.dto;

public class EventRegistrationSummary {

    private EventRegistrationResponse registration;
    private EventResponse event;
    private TicketResponse ticket;

    public EventRegistrationSummary() {
    }

    public EventRegistrationSummary(
            EventRegistrationResponse registration,
            EventResponse event,
            TicketResponse ticket) {
        this.registration = registration;
        this.event = event;
        this.ticket = ticket;
    }

    public EventRegistrationResponse getRegistration() {
        return registration;
    }

    public EventResponse getEvent() {
        return event;
    }

    public TicketResponse getTicket() {
        return ticket;
    }
}
