package com.example.nonprofit.report_proxy;

import com.example.nonprofit.repositories.DonationRepository;
import org.springframework.stereotype.Component;

@Component
public class DonationReportProxy extends LazyAdminReportProxy {

    private final DonationRepository donationRepository;

    public DonationReportProxy(DonationRepository donationRepository) {
        super(RealDonationReport.ID, RealDonationReport.TITLE, RealDonationReport.DESCRIPTION);
        this.donationRepository = donationRepository;
    }

    @Override
    protected AdminReport loadRealReport() {
        return new RealDonationReport(donationRepository);
    }
}
