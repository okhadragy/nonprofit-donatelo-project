package com.example.nonprofit.controllers;

import com.example.nonprofit.dto.AdminReportData;
import com.example.nonprofit.dto.AdminReportSummary;
import com.example.nonprofit.services.AdminReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    private final AdminReportService adminReportService;

    public AdminReportController(AdminReportService adminReportService) {
        this.adminReportService = adminReportService;
    }

    @GetMapping
    public List<AdminReportSummary> getAvailableReports() {
        return adminReportService.getAvailableReports();
    }

    @GetMapping("/{id}")
    public AdminReportData getReport(@PathVariable String id) {
        return adminReportService.getReport(id);
    }

    @PostMapping("/{id}/refresh")
    public AdminReportData refreshReport(@PathVariable String id) {
        return adminReportService.refreshReport(id);
    }
}
