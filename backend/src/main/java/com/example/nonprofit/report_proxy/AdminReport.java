package com.example.nonprofit.report_proxy;

import com.example.nonprofit.dto.AdminReportData;

public interface AdminReport {
    String getId();
    String getTitle();
    String getDescription();
    boolean isLoaded();
    AdminReportData getReportData();
    AdminReportData refresh();
}
