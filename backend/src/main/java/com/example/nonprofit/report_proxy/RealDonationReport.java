package com.example.nonprofit.report_proxy;

import com.example.nonprofit.dto.AdminReportData;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.repositories.DonationRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RealDonationReport implements AdminReport {

    public static final String ID = "donations";
    public static final String TITLE = "Donation Summary Report";
    public static final String DESCRIPTION = "Totals and status breakdown of donations grouped by payment method.";

    private final AdminReportData data;

    public RealDonationReport(DonationRepository donationRepository) {
        this.data = buildReport(donationRepository);
    }

    private AdminReportData buildReport(DonationRepository donationRepository) {
        List<Donation> donations = donationRepository.findAll();

        BigDecimal completedAmount = BigDecimal.ZERO;
        int completedCount = 0;
        int pendingCount = 0;
        int cancelledCount = 0;
        int refundedCount = 0;

        Map<String, List<Donation>> byMethod = new LinkedHashMap<>();
        for (Donation donation : donations) {
            String method = donation.getMethod() != null
                    ? donation.getMethod().trim().toUpperCase(Locale.ROOT)
                    : "UNKNOWN";
            byMethod.computeIfAbsent(method, k -> new ArrayList<>()).add(donation);

            DonationStatus status = donation.getStatus();
            if (status == DonationStatus.COMPLETED) {
                completedCount++;
                if (donation.getAmount() != null) {
                    completedAmount = completedAmount.add(donation.getAmount());
                }
            } else if (status == DonationStatus.PENDING) {
                pendingCount++;
            } else if (status == DonationStatus.CANCELLED) {
                cancelledCount++;
            } else if (status == DonationStatus.REFUNDED) {
                refundedCount++;
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, List<Donation>> entry : byMethod.entrySet()) {
            BigDecimal methodCompletedAmount = BigDecimal.ZERO;
            int methodCompletedCount = 0;
            for (Donation d : entry.getValue()) {
                if (d.getStatus() == DonationStatus.COMPLETED) {
                    methodCompletedCount++;
                    if (d.getAmount() != null) {
                        methodCompletedAmount = methodCompletedAmount.add(d.getAmount());
                    }
                }
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("method", entry.getKey());
            row.put("totalCount", entry.getValue().size());
            row.put("completedCount", methodCompletedCount);
            row.put("completedAmount", methodCompletedAmount);
            rows.add(row);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalDonations", donations.size());
        summary.put("completedAmount", completedAmount);
        summary.put("completedCount", completedCount);
        summary.put("pendingCount", pendingCount);
        summary.put("cancelledCount", cancelledCount);
        summary.put("refundedCount", refundedCount);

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
