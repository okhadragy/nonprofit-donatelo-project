package com.example.nonprofit.report_proxy;

import com.example.nonprofit.dto.AdminReportData;
import com.example.nonprofit.models.events.Event;
import com.example.nonprofit.models.events.EventRegistration;
import com.example.nonprofit.repositories.EventRegistrationRepository;
import com.example.nonprofit.repositories.EventRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RealAttendanceReport implements AdminReport {

    public static final String ID = "attendance";
    public static final String TITLE = "Event Attendance Report";
    public static final String DESCRIPTION = "Summary of event registrations and attendance statuses across events.";

    private final AdminReportData data;

    public RealAttendanceReport(
            EventRepository eventRepository,
            EventRegistrationRepository registrationRepository) {
        this.data = buildReport(eventRepository, registrationRepository);
    }

    private AdminReportData buildReport(
            EventRepository eventRepository,
            EventRegistrationRepository registrationRepository) {
        List<Event> events = eventRepository.findAll();
        List<Map<String, Object>> rows = new ArrayList<>();

        int totalRegistrations = 0;
        int totalAttended = 0;
        int totalConfirmed = 0;

        for (Event event : events) {
            List<EventRegistration> regs = registrationRepository.findByEventId(event.getId());
            int attended = 0;
            int confirmed = 0;

            for (EventRegistration reg : regs) {
                String status = reg.getAttendanceStatus();
                if ("Attended".equalsIgnoreCase(status)) {
                    attended++;
                } else if ("Confirmed".equalsIgnoreCase(status)) {
                    confirmed++;
                }
            }

            totalRegistrations += regs.size();
            totalAttended += attended;
            totalConfirmed += confirmed;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("eventId", event.getId());
            row.put("eventTitle", event.getTitle());
            row.put("status", event.getStatus());
            row.put("totalRegistrations", regs.size());
            row.put("attended", attended);
            row.put("confirmed", confirmed);
            rows.add(row);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalEvents", events.size());
        summary.put("totalRegistrations", totalRegistrations);
        summary.put("totalAttended", totalAttended);
        summary.put("totalConfirmed", totalConfirmed);

        return new AdminReportData(ID, TITLE, LocalDateTime.now(), summary, rows);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getTitle() {
        return TITLE;
    }

    @Override
    public String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public boolean isLoaded() {
        return true;
    }

    @Override
    public AdminReportData getReportData() {
        return data;
    }

    @Override
    public AdminReportData refresh() {
        return data;
    }
}
