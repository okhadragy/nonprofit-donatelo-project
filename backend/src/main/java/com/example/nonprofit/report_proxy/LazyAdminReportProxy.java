package com.example.nonprofit.report_proxy;

import com.example.nonprofit.dto.AdminReportData;

public abstract class LazyAdminReportProxy implements AdminReport {

    private final String id;
    private final String title;
    private final String description;
    private volatile AdminReport realReport;

    protected LazyAdminReportProxy(String id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public boolean isLoaded() {
        return realReport != null;
    }

    @Override
    public synchronized AdminReportData getReportData() {
        if (realReport == null) {
            realReport = loadRealReport();
        }
        return realReport.getReportData();
    }

    @Override
    public synchronized AdminReportData refresh() {
        realReport = null;
        return getReportData();
    }

    protected abstract AdminReport loadRealReport();
}
