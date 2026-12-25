package com.queueflow.service;

import com.queueflow.dto.AnalyticsDtos.*;
import com.queueflow.entity.Appointment;
import com.queueflow.entity.AppointmentStatus;
import com.queueflow.entity.QueueEntry;
import com.queueflow.entity.Role;
import com.queueflow.repository.AppointmentRepository;
import com.queueflow.repository.QueueEntryRepository;
import com.queueflow.repository.ServiceOfferingRepository;
import com.queueflow.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final AppointmentRepository appointments;
    private final QueueEntryRepository queueEntries;
    private final UserRepository users;
    private final ServiceOfferingRepository services;
    private final CacheService cache;

    public AnalyticsService(
        AppointmentRepository appointments,
        QueueEntryRepository queueEntries,
        UserRepository users,
        ServiceOfferingRepository services,
        CacheService cache
    ) {
        this.appointments = appointments;
        this.queueEntries = queueEntries;
        this.users = users;
        this.services = services;
        this.cache = cache;
    }

    public DashboardSummaryResponse getDashboardSummary(LocalDate date) {
        String key = "queueflow:analytics:" + date;
        return cache.get(key, DashboardSummaryResponse.class).orElseGet(() -> {
            DashboardSummaryResponse summary = computeSummary(date);
            cache.set(key, summary, Duration.ofSeconds(15));
            return summary;
        });
    }

    private DashboardSummaryResponse computeSummary(LocalDate date) {
        long waiting = appointments.countByAppointmentDateAndStatus(date, AppointmentStatus.WAITING);
        long serving = appointments.countByAppointmentDateAndStatus(date, AppointmentStatus.SERVING);
        long completed = appointments.countByAppointmentDateAndStatus(date, AppointmentStatus.COMPLETED);
        long skipped = appointments.countByAppointmentDateAndStatus(date, AppointmentStatus.SKIPPED);
        long cancelled = appointments.countByAppointmentDateAndStatus(date, AppointmentStatus.CANCELLED);
        long total = waiting + serving + completed + skipped + cancelled;

        List<QueueEntry> served = queueEntries.findByQueueDateAndStartedAtIsNotNull(date);
        double avgWait = served.stream()
            .mapToLong(q -> Math.max(0, Duration.between(q.getCreatedAt(), q.getStartedAt()).toMinutes()))
            .average()
            .orElse(0.0);

        return new DashboardSummaryResponse(
            date,
            total,
            appointments.count(),
            waiting,
            serving,
            completed,
            skipped,
            cancelled,
            Math.round(avgWait * 10.0) / 10.0,
            users.count(),
            users.countByRole(Role.STAFF),
            services.findByActiveTrueOrderByCategoryAscNameAsc().size()
        );
    }

    public AnalyticsReportResponse getAnalyticsReport(LocalDate date) {
        DashboardSummaryResponse summary = getDashboardSummary(date);

        LocalDate start = date.minusDays(6);
        List<Appointment> weekAppointments = appointments.findByAppointmentDateBetweenOrderByAppointmentDateAsc(start, date);

        // Peak appointment hours histogram (09:00 to 17:00 + any actual appointment hours)
        Map<Integer, Long> hourMap = new TreeMap<>();
        for (int h = 9; h <= 17; h++) hourMap.put(h, 0L);
        for (Appointment a : weekAppointments) {
            int hour = a.getAppointmentTime() != null ? a.getAppointmentTime().getHour() : a.getCreatedAt().getHour();
            hourMap.merge(hour, 1L, Long::sum);
        }
        List<HourlyCount> peakHours = hourMap.entrySet().stream()
            .map(e -> new HourlyCount(String.format("%02d:00", e.getKey()), e.getValue()))
            .toList();

        // Breakdown by service
        Map<String, List<Appointment>> groupedByService = weekAppointments.stream()
            .collect(Collectors.groupingBy(Appointment::getServiceName, TreeMap::new, Collectors.toList()));
        List<ServiceBreakdown> byService = groupedByService.entrySet().stream()
            .map(e -> {
                List<Appointment> list = e.getValue();
                return new ServiceBreakdown(
                    e.getKey(),
                    list.size(),
                    list.stream().filter(a -> a.getStatus() == AppointmentStatus.WAITING).count(),
                    list.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count(),
                    list.stream().filter(a -> a.getStatus() == AppointmentStatus.CANCELLED).count()
                );
            })
            .toList();

        // Daily trend last 7 days
        Map<LocalDate, List<Appointment>> groupedByDate = weekAppointments.stream()
            .collect(Collectors.groupingBy(Appointment::getAppointmentDate));
        List<DailyTrend> dailyTrends = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            List<Appointment> list = groupedByDate.getOrDefault(d, List.of());
            dailyTrends.add(new DailyTrend(
                d,
                list.size(),
                list.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count(),
                list.stream().filter(a -> a.getStatus() == AppointmentStatus.CANCELLED).count()
            ));
        }

        return new AnalyticsReportResponse(summary, peakHours, byService, dailyTrends);
    }
}
