package com.example.nonprofit.report_proxy;

import com.example.nonprofit.dto.AdminReportData;
import com.example.nonprofit.dto.AdminReportSummary;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.events.Event;
import com.example.nonprofit.models.events.EventRegistration;
import com.example.nonprofit.models.users.Donor;
import com.example.nonprofit.repositories.DonationRepository;
import com.example.nonprofit.repositories.EventRegistrationRepository;
import com.example.nonprofit.repositories.EventRepository;
import com.example.nonprofit.services.AdminReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminReportProxyTest {

    private EventRepository eventRepository;
    private EventRegistrationRepository registrationRepository;
    private DonationRepository donationRepository;
    private AttendanceReportProxy attendanceProxy;
    private DonationReportProxy donationProxy;
    private AdminReportService reportService;

    @BeforeEach
    void setUp() {
        eventRepository = mock(EventRepository.class);
        registrationRepository = mock(EventRegistrationRepository.class);
        donationRepository = mock(DonationRepository.class);
        attendanceProxy = new AttendanceReportProxy(eventRepository, registrationRepository);
        donationProxy = new DonationReportProxy(donationRepository);
        reportService = new AdminReportService(List.of(attendanceProxy, donationProxy));
    }

    @Test
    void listingReportsDoesNotLoadRealReportsOrQueryRepositories() {
        List<AdminReportSummary> summaries = reportService.getAvailableReports();

        assertEquals(2, summaries.size());
        assertFalse(summaries.get(0).isLoaded());
        assertFalse(summaries.get(1).isLoaded());
        verifyNoInteractions(eventRepository, registrationRepository, donationRepository);
    }

    @Test
    void requestingOneReportLazyLoadsOnlyThatReportAndCachesResult() {
        Event gala = new Event("Gala", new Date(), "Cairo", "Planned", null);
        Donor donor = new Donor("Sara", "sara@example.com", "sara", "pw");
        EventRegistration reg1 = new EventRegistration(donor, "Attended", gala, null);
        EventRegistration reg2 = new EventRegistration(donor, "Confirmed", gala, null);

        when(eventRepository.findAll()).thenReturn(List.of(gala));
        when(registrationRepository.findByEventId(null)).thenReturn(List.of(reg1, reg2));

        AdminReportData firstLoad = reportService.getReport("attendance");
        AdminReportData secondLoad = reportService.getReport("attendance");

        assertTrue(attendanceProxy.isLoaded());
        assertFalse(donationProxy.isLoaded());
        assertEquals(1, firstLoad.getSummary().get("totalEvents"));
        assertEquals(2, firstLoad.getSummary().get("totalRegistrations"));
        assertEquals(1, firstLoad.getSummary().get("totalAttended"));
        assertEquals(1, firstLoad.getSummary().get("totalConfirmed"));
        assertSame(firstLoad, secondLoad);

        verify(eventRepository, times(1)).findAll();
        verify(registrationRepository, times(1)).findByEventId(null);
        verifyNoInteractions(donationRepository);
    }

    @Test
    void refreshClearsCachedReportAndReloadsLatestData() {
        Donation d1 = new Donation(new BigDecimal("100.00"), new Date(), "CARD", null);
        d1.complete();
        when(donationRepository.findAll()).thenReturn(List.of(d1));

        AdminReportData initial = reportService.getReport("donations");
        assertEquals(1, initial.getSummary().get("totalDonations"));
        assertEquals(new BigDecimal("100.00"), initial.getSummary().get("completedAmount"));

        Donation d2 = new Donation(new BigDecimal("50.00"), new Date(), "CASH", null);
        when(donationRepository.findAll()).thenReturn(List.of(d1, d2));

        AdminReportData refreshed = reportService.refreshReport("donations");
        assertEquals(2, refreshed.getSummary().get("totalDonations"));
        assertEquals(1, refreshed.getSummary().get("pendingCount"));
        verify(donationRepository, times(2)).findAll();
    }

    @Test
    void unknownReportIdThrowsNotFound() {
        assertThrows(ResponseStatusException.class, () -> reportService.getReport("unknown"));
        assertThrows(ResponseStatusException.class, () -> reportService.refreshReport("unknown"));
    }
}
