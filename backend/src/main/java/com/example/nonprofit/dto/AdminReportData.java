package com.example.nonprofit.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AdminReportData {

    private final String reportId;
    private final String title;
    private final LocalDateTime generatedAt;
    private final Map<String, Object> summary;
    private final List<Map<String, Object>> rows;

    public AdminReportData(
            String reportId,
            String title,
            LocalDateTime generatedAt,
            Map<String, Object> summary,
            List<Map<String, Object>> rows) {
        this.reportId = reportId;
        this.title = title;
        this.generatedAt = generatedAt;
        this.summary = summary;
        this.rows = rows;
    }

    public String getReportId() {
        return reportId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public Map<String, Object> getSummary() {
        return summary;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }
}
