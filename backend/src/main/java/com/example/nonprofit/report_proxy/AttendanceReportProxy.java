package com.example.nonprofit.report_proxy;

import com.example.nonprofit.repositories.EventRegistrationRepository;
import com.example.nonprofit.repositories.EventRepository;
import org.springframework.stereotype.Component;

@Component
public class AttendanceReportProxy extends LazyAdminReportProxy {

    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;

    public AttendanceReportProxy(
            EventRepository eventRepository,
            EventRegistrationRepository registrationRepository) {
        super(RealAttendanceReport.ID, RealAttendanceReport.TITLE, RealAttendanceReport.DESCRIPTION);
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
    }

    @Override
    protected AdminReport loadRealReport() {
        return new RealAttendanceReport(eventRepository, registrationRepository);
    }
}
