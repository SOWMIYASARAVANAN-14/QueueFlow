package com.queueflow.dto;

import java.time.LocalDate;
import java.util.List;

public record AnalyticsDtos() {
    public record DashboardSummaryResponse(
        LocalDate date,
        long total,
        long totalAllTime,
        long waiting,
        long serving,
        long completed,
        long skipped,
        long cancelled,
        double averageWaitMinutes,
        long totalUsers,
        long totalStaff,
        long activeServices
    ) {}

    public record HourlyCount(
        String hour,
        long count
    ) {}

    public record ServiceBreakdown(
        String serviceName,
        long total,
        long waiting,
        long completed,
        long cancelled
    ) {}

    public record DailyTrend(
        LocalDate date,
        long total,
        long completed,
        long cancelled
    ) {}

    public record AnalyticsReportResponse(
        DashboardSummaryResponse summary,
        List<HourlyCount> peakHours,
        List<ServiceBreakdown> byService,
        List<DailyTrend> lastSevenDays
    ) {}
}
