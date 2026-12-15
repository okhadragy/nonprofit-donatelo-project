package com.example.nonprofit.services;

import com.example.nonprofit.dto.AdminReportData;
import com.example.nonprofit.dto.AdminReportSummary;
import com.example.nonprofit.report_proxy.AdminReport;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminReportService {

    private final Map<String, AdminReport> reports = new LinkedHashMap<>();

    public AdminReportService(List<AdminReport> reportProxies) {
        for (AdminReport report : reportProxies) {
            reports.put(report.getId(), report);
        }
    }

    public List<AdminReportSummary> getAvailableReports() {
        return reports.values().stream()
                .map(AdminReportSummary::fromReport)
                .collect(Collectors.toList());
    }

    public AdminReportData getReport(String id) {
        return findReportOrThrow(id).getReportData();
    }

    public AdminReportData refreshReport(String id) {
        return findReportOrThrow(id).refresh();
    }

    private AdminReport findReportOrThrow(String id) {
        AdminReport report = reports.get(id);
        if (report == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found: " + id);
        }
        return report;
    }
}
