package com.example.nonprofit.report_proxy;

import com.example.nonprofit.dto.AdminReportData;
import com.example.nonprofit.models.donations.Donation;
import com.example.nonprofit.models.donations.DonationStatus;
import com.example.nonprofit.repositories.DonationRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
        Map<String, Object> summary = buildSummary(donations);
        List<Map<String, Object>> rows = buildRowsByMethod(donations);
        return new AdminReportData(ID, TITLE, LocalDateTime.now(), summary, rows);
    }

    private Map<String, Object> buildSummary(List<Donation> donations) {
        BigDecimal completedAmount = BigDecimal.ZERO;
        int completedCount = 0;
        int pendingCount = 0;
        int cancelledCount = 0;
        int refundedCount = 0;

        for (Donation d : donations) {
            if (d.getStatus() == DonationStatus.COMPLETED) {
                completedCount++;
                if (d.getAmount() != null) {
                    completedAmount = completedAmount.add(d.getAmount());
                }
            } else if (d.getStatus() == DonationStatus.PENDING) {
                pendingCount++;
            } else if (d.getStatus() == DonationStatus.CANCELLED) {
                cancelledCount++;
            } else if (d.getStatus() == DonationStatus.REFUNDED) {
                refundedCount++;
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalDonations", donations.size());
        summary.put("completedAmount", completedAmount);
        summary.put("completedCount", completedCount);
        summary.put("pendingCount", pendingCount);
        summary.put("cancelledCount", cancelledCount);
        summary.put("refundedCount", refundedCount);
        return summary;
    }

    private List<Map<String, Object>> buildRowsByMethod(List<Donation> donations) {
        Set<String> methods = new LinkedHashSet<>();
        for (Donation d : donations) {
            methods.add(normalizeMethod(d.getMethod()));
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (String method : methods) {
            int totalCount = 0;
            int completedCount = 0;
            BigDecimal completedAmount = BigDecimal.ZERO;

            for (Donation d : donations) {
                if (!method.equals(normalizeMethod(d.getMethod()))) {
                    continue;
                }
                totalCount++;
                if (d.getStatus() == DonationStatus.COMPLETED) {
                    completedCount++;
                    if (d.getAmount() != null) {
                        completedAmount = completedAmount.add(d.getAmount());
                    }
                }
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("method", method);
            row.put("totalCount", totalCount);
            row.put("completedCount", completedCount);
            row.put("completedAmount", completedAmount);
            rows.add(row);
        }
        return rows;
    }

    private String normalizeMethod(String method) {
        if (method == null || method.isBlank()) {
            return "UNKNOWN";
        }
        return method.trim().toUpperCase(Locale.ROOT);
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
