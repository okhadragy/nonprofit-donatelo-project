package com.example.nonprofit.dto;

import com.example.nonprofit.report_proxy.AdminReport;

public class AdminReportSummary {

    private final String id;
    private final String title;
    private final String description;
    private final boolean loaded;

    public AdminReportSummary(String id, String title, String description, boolean loaded) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.loaded = loaded;
    }

    public static AdminReportSummary fromReport(AdminReport report) {
        return new AdminReportSummary(
                report.getId(),
                report.getTitle(),
                report.getDescription(),
                report.isLoaded());
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isLoaded() {
        return loaded;
    }
}
