package com.queueflow.controller;

import com.queueflow.dto.AnalyticsDtos.AnalyticsReportResponse;
import com.queueflow.dto.AnalyticsDtos.DashboardSummaryResponse;
import com.queueflow.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
@Tag(name = "Dashboard & Analytics", description = "Real-time operational metrics and reports backed by PostgreSQL")
public class AnalyticsController {

    private final AnalyticsService analytics;

    public AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get dashboard metrics for a date")
    public DashboardSummaryResponse dashboard(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return analytics.getDashboardSummary(date == null ? LocalDate.now() : date);
    }

    @GetMapping("/analytics/report")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get detailed analytics report including peak hours, service breakdown, and 7-day trend")
    public AnalyticsReportResponse report(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return analytics.getAnalyticsReport(date == null ? LocalDate.now() : date);
    }
}
