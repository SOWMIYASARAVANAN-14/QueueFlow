package com.queueflow.service;

import com.queueflow.dto.QueueDtos.QueueBoardResponse;
import com.queueflow.dto.QueueDtos.QueueEntryResponse;
import com.queueflow.dto.QueueDtos.QueueEventMessage;
import com.queueflow.entity.*;
import com.queueflow.exception.BadRequestException;
import com.queueflow.exception.ResourceNotFoundException;
import com.queueflow.repository.AppointmentRepository;
import com.queueflow.repository.QueueCounterRepository;
import com.queueflow.repository.QueueEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class QueueService {

    private static final Logger log = LoggerFactory.getLogger(QueueService.class);
    private static final String GLOBAL_KEY = "GLOBAL";

    private final QueueCounterRepository counters;
    private final QueueEntryRepository entries;
    private final AppointmentRepository appointments;
    private final NotificationService notifications;
    private final CacheService cache;
    private final SimpMessagingTemplate messaging;
    private final int approachingThreshold;

    public QueueService(
        QueueCounterRepository counters,
        QueueEntryRepository entries,
        AppointmentRepository appointments,
        NotificationService notifications,
        CacheService cache,
        SimpMessagingTemplate messaging,
        @Value("${app.notifications.queue-turn-threshold:2}") int approachingThreshold
    ) {
        this.counters = counters;
        this.entries = entries;
        this.appointments = appointments;
        this.notifications = notifications;
        this.cache = cache;
        this.messaging = messaging;
        this.approachingThreshold = approachingThreshold;
    }

    /**
     * Concurrency-safe sequential queue number generation backed by a pessimistic
     * write lock (SELECT ... FOR UPDATE) on queue_counters.
     */
    @Transactional
    public int allocateNextQueueNumber(LocalDate date) {
        QueueCounter counter = counters.findForUpdate(date, GLOBAL_KEY)
            .orElseGet(() -> createCounterSafely(date, GLOBAL_KEY));
        int next = counter.getLastNumber() + 1;
        counter.setLastNumber(next);
        counters.save(counter);
        return next;
    }

    private QueueCounter createCounterSafely(LocalDate date, String key) {
        try {
            QueueCounter qc = new QueueCounter();
            qc.setAppointmentDate(date);
            qc.setServiceKey(key);
            long existingMax = appointments.findByAppointmentDateOrderByQueueNumberAsc(date).stream()
                .mapToInt(Appointment::getQueueNumber)
                .max()
                .orElse(0);
            qc.setLastNumber((int) existingMax);
            return counters.saveAndFlush(qc);
        } catch (DataIntegrityViolationException ex) {
            return counters.findForUpdate(date, key)
                .orElseThrow(() -> ex);
        }
    }

    @Transactional
    public QueueEntry createEntryForAppointment(Appointment appointment) {
        QueueEntry entry = new QueueEntry();
        entry.setAppointment(appointment);
        entry.setService(appointment.getService());
        entry.setServiceName(appointment.getServiceName());
        entry.setQueueDate(appointment.getAppointmentDate());
        entry.setQueueNumber(appointment.getQueueNumber());
        entry.setStatus(QueueStatus.WAITING);
        entry.setQueuePosition(0);
        entry.setEstimatedWaitMinutes(0);
        entry = entries.save(entry);
        recalculatePositions(appointment.getAppointmentDate(), false);
        return entries.findById(entry.getId()).orElse(entry);
    }

    @Transactional
    public void syncRescheduledEntry(Appointment appointment, LocalDate oldDate) {
        QueueEntry entry = entries.findByAppointmentId(appointment.getId())
            .orElseGet(() -> createEntryForAppointment(appointment));
        entry.setQueueDate(appointment.getAppointmentDate());
        entry.setQueueNumber(appointment.getQueueNumber());
        entry.setService(appointment.getService());
        entry.setServiceName(appointment.getServiceName());
        entry.setStatus(QueueStatus.WAITING);
        entry.setNotifiedApproaching(false);
        entries.save(entry);
        if (oldDate != null && !oldDate.equals(appointment.getAppointmentDate())) {
            recalculatePositions(oldDate, false);
            broadcastQueueUpdate("QUEUE_UPDATED", oldDate, null, null, null, null);
        }
        recalculatePositions(appointment.getAppointmentDate(), false);
        broadcastQueueUpdate("QUEUE_UPDATED", appointment.getAppointmentDate(),
            appointment.getService() == null ? null : appointment.getService().getId(),
            appointment.getId(), appointment.getQueueNumber(), "WAITING");
    }

    @Transactional
    public QueueEntryResponse transitionStatus(Long appointmentId, QueueStatus targetStatus, String reason) {
        Appointment appointment = appointments.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
        QueueEntry entry = entries.findByAppointmentId(appointmentId)
            .orElseGet(() -> {
                QueueEntry qe = new QueueEntry();
                qe.setAppointment(appointment);
                qe.setService(appointment.getService());
                qe.setServiceName(appointment.getServiceName());
                qe.setQueueDate(appointment.getAppointmentDate());
                qe.setQueueNumber(appointment.getQueueNumber());
                qe.setStatus(QueueStatus.valueOf(appointment.getStatus().name()));
                return entries.save(qe);
            });

        validateTransition(entry.getStatus(), targetStatus);

        Instant now = Instant.now();
        LocalDateTime nowLocal = LocalDateTime.now();
        entry.setStatus(targetStatus);
        appointment.setStatus(AppointmentStatus.valueOf(targetStatus.name()));

        switch (targetStatus) {
            case SERVING -> {
                entry.setCalledAt(now);
                entry.setStartedAt(now);
                appointment.setStartedAt(nowLocal);
                notifications.notify(
                    appointment.getUser(),
                    appointment.getEmail(),
                    appointment,
                    NotificationType.QUEUE_SERVING_NOW,
                    "It's Your Turn!",
                    String.format("Queue #%03d (%s) is now being served. Please proceed to the counter.",
                        appointment.getQueueNumber(), appointment.getServiceName())
                );
            }
            case COMPLETED -> {
                if (entry.getStartedAt() == null) entry.setStartedAt(now);
                entry.setCompletedAt(now);
                appointment.setCompletedAt(nowLocal);
                notifications.notify(
                    appointment.getUser(),
                    appointment.getEmail(),
                    appointment,
                    NotificationType.SERVICE_COMPLETED,
                    "Service Completed",
                    String.format("Thank you! Your %s appointment (%s, Queue #%03d) has been completed.",
                        appointment.getServiceName(), appointment.getReferenceCode(), appointment.getQueueNumber())
                );
            }
            case SKIPPED -> {
                entry.setSkippedAt(now);
                if (reason != null && !reason.isBlank()) {
                    appointment.setCancellationReason(reason.trim());
                }
            }
            case CANCELLED -> {
                appointment.setCancelledAt(nowLocal);
                if (reason != null && !reason.isBlank()) {
                    appointment.setCancellationReason(reason.trim());
                }
            }
            case WAITING -> {
                entry.setSkippedAt(null);
                entry.setNotifiedApproaching(false);
            }
        }

        appointments.save(appointment);
        entries.save(entry);

        recalculatePositions(entry.getQueueDate(), true);

        Long serviceId = entry.getService() == null ? null : entry.getService().getId();
        invalidateCache(entry.getQueueDate());
        broadcastQueueUpdate("QUEUE_" + targetStatus.name(), entry.getQueueDate(), serviceId,
            appointment.getId(), entry.getQueueNumber(), targetStatus.name());

        QueueEntry refreshed = entries.findDetailedByAppointmentId(appointmentId).orElse(entry);
        return toResponse(refreshed);
    }

    @Transactional
    public void recalculatePositions(LocalDate date, boolean sendTurnAlerts) {
        List<QueueEntry> all = entries.findBoardEntriesForDate(date);
        int position = 1;
        int cumulativeMinutes = 0;

        for (QueueEntry qe : all) {
            int serviceDuration = (qe.getService() != null && qe.getService().getDurationMinutes() != null)
                ? qe.getService().getDurationMinutes() : 15;

            if (qe.getStatus() == QueueStatus.WAITING) {
                qe.setQueuePosition(position);
                qe.setEstimatedWaitMinutes(cumulativeMinutes);
                if (sendTurnAlerts && position <= approachingThreshold && !qe.isNotifiedApproaching()) {
                    qe.setNotifiedApproaching(true);
                    Appointment a = qe.getAppointment();
                    notifications.notify(
                        a.getUser(),
                        a.getEmail(),
                        a,
                        NotificationType.QUEUE_TURN_APPROACHING,
                        "Your Turn Is Approaching",
                        String.format("Queue #%03d (%s) is at position #%d. Estimated wait: %d minute(s).",
                            qe.getQueueNumber(), qe.getServiceName(), position, cumulativeMinutes)
                    );
                }
                position++;
                cumulativeMinutes += serviceDuration;
            } else if (qe.getStatus() == QueueStatus.SERVING) {
                qe.setQueuePosition(0);
                qe.setEstimatedWaitMinutes(0);
            } else {
                qe.setQueuePosition(0);
                qe.setEstimatedWaitMinutes(0);
            }
        }
        entries.saveAll(all);
        invalidateCache(date);
    }

    public QueueBoardResponse getBoard(LocalDate date, Long serviceId) {
        String cacheKey = cacheKey(date, serviceId);
        return cache.get(cacheKey, QueueBoardResponse.class).orElseGet(() -> {
            QueueBoardResponse board = buildBoard(date, serviceId);
            cache.set(cacheKey, board, Duration.ofSeconds(15));
            return board;
        });
    }

    public QueueEntryResponse getEntryByAppointment(Long appointmentId) {
        QueueEntry entry = entries.findDetailedByAppointmentId(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Queue entry not found for this appointment."));
        return toResponse(entry);
    }

    public QueueBoardResponse buildBoard(LocalDate date, Long serviceId) {
        List<QueueEntry> all = (serviceId == null)
            ? entries.findBoardEntriesForDate(date)
            : entries.findBoardEntriesForDateAndService(date, serviceId);
        List<QueueEntryResponse> mapped = all.stream().map(this::toResponse).toList();

        List<QueueEntryResponse> waiting = mapped.stream().filter(x -> "WAITING".equals(x.status())).toList();
        List<QueueEntryResponse> serving = mapped.stream().filter(x -> "SERVING".equals(x.status())).toList();
        List<QueueEntryResponse> completed = mapped.stream().filter(x -> "COMPLETED".equals(x.status())).toList();
        List<QueueEntryResponse> skipped = mapped.stream().filter(x -> "SKIPPED".equals(x.status())).toList();
        List<QueueEntryResponse> cancelled = mapped.stream().filter(x -> "CANCELLED".equals(x.status())).toList();

        QueueEntryResponse current = serving.isEmpty() ? null : serving.get(0);
        String serviceName = (serviceId != null && !all.isEmpty()) ? all.get(0).getServiceName() : "All Services";
        int avgWait = (int) Math.round(computeAverageWaitMinutes(all));

        return new QueueBoardResponse(
            date,
            serviceId,
            serviceName,
            current,
            waiting,
            serving,
            completed,
            skipped,
            cancelled,
            mapped.size(),
            waiting.size(),
            serving.size(),
            completed.size(),
            skipped.size(),
            cancelled.size(),
            avgWait,
            Instant.now()
        );
    }

    public double computeAverageWaitMinutes(List<QueueEntry> list) {
        return list.stream()
            .filter(q -> q.getStartedAt() != null && q.getCreatedAt() != null)
            .mapToLong(q -> Math.max(0, Duration.between(q.getCreatedAt(), q.getStartedAt()).toMinutes()))
            .average()
            .orElse(0.0);
    }

    public void broadcastQueueUpdate(
        String eventType,
        LocalDate date,
        Long serviceId,
        Long appointmentId,
        Integer queueNumber,
        String status
    ) {
        try {
            QueueBoardResponse globalBoard = buildBoard(date, null);
            QueueEventMessage msg = new QueueEventMessage(
                eventType, date, serviceId, appointmentId, queueNumber, status, globalBoard, Instant.now()
            );
            messaging.convertAndSend("/topic/queue/" + date, msg);
            if (serviceId != null) {
                QueueBoardResponse svcBoard = buildBoard(date, serviceId);
                QueueEventMessage svcMsg = new QueueEventMessage(
                    eventType, date, serviceId, appointmentId, queueNumber, status, svcBoard, Instant.now()
                );
                messaging.convertAndSend("/topic/queue/" + serviceId + "/" + date, svcMsg);
            }
        } catch (Exception ex) {
            log.debug("WebSocket queue broadcast skipped: {}", ex.getMessage());
        }
    }

    private void validateTransition(QueueStatus from, QueueStatus to) {
        if (from == to) return;
        boolean allowed = switch (from) {
            case WAITING -> to == QueueStatus.SERVING || to == QueueStatus.SKIPPED || to == QueueStatus.CANCELLED;
            case SERVING -> to == QueueStatus.COMPLETED || to == QueueStatus.SKIPPED || to == QueueStatus.CANCELLED;
            case SKIPPED -> to == QueueStatus.WAITING || to == QueueStatus.SERVING || to == QueueStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new BadRequestException("Cannot transition queue status from " + from + " to " + to + ".");
        }
    }

    public QueueEntryResponse toResponse(QueueEntry qe) {
        Appointment a = qe.getAppointment();
        return new QueueEntryResponse(
            qe.getId(),
            a.getId(),
            a.getReferenceCode(),
            a.getCustomerName(),
            a.getEmail(),
            qe.getService() == null ? null : qe.getService().getId(),
            qe.getServiceName(),
            qe.getQueueDate(),
            a.getAppointmentTime(),
            qe.getQueueNumber(),
            qe.getQueuePosition(),
            qe.getStatus().name(),
            qe.getEstimatedWaitMinutes(),
            qe.getCalledAt(),
            qe.getStartedAt(),
            qe.getCompletedAt(),
            qe.getSkippedAt(),
            qe.getUpdatedAt()
        );
    }

    private void invalidateCache(LocalDate date) {
        cache.deleteByPattern("queueflow:board:" + date + ":*");
        cache.delete("queueflow:analytics:" + date);
    }

    private String cacheKey(LocalDate date, Long serviceId) {
        return "queueflow:board:" + date + ":" + (serviceId == null ? "all" : serviceId);
    }
}
