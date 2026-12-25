package com.queueflow.service;

import com.queueflow.dto.NotificationDtos.NotificationResponse;
import com.queueflow.dto.PageResponse;
import com.queueflow.entity.*;
import com.queueflow.exception.ResourceNotFoundException;
import com.queueflow.repository.AppointmentRepository;
import com.queueflow.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final AppointmentRepository appointments;
    private final EmailProvider emailProvider;
    private final SimpMessagingTemplate messaging;
    private final int reminderMinutes;

    public NotificationService(
        NotificationRepository notifications,
        AppointmentRepository appointments,
        EmailProvider emailProvider,
        SimpMessagingTemplate messaging,
        @Value("${app.notifications.reminder-minutes:60}") int reminderMinutes
    ) {
        this.notifications = notifications;
        this.appointments = appointments;
        this.emailProvider = emailProvider;
        this.messaging = messaging;
        this.reminderMinutes = reminderMinutes;
    }

    @Transactional
    public NotificationResponse notify(
        User user,
        String recipientEmail,
        Appointment appointment,
        NotificationType type,
        String title,
        String message
    ) {
        Notification n = new Notification();
        n.setUser(user);
        n.setRecipientEmail(recipientEmail);
        n.setAppointment(appointment);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setChannel("EMAIL".equals(emailProvider.providerName()) ? "EMAIL+IN_APP" : "IN_APP");

        boolean emailSent = false;
        try {
            emailSent = emailProvider.send(recipientEmail, "[QueueFlow] " + title, message);
        } catch (Exception ex) {
            log.warn("Notification email error for {}: {}", recipientEmail, ex.getMessage());
        }

        n.setSent(true);
        n.setSentAt(Instant.now());
        n.setDeliveryStatus(emailSent ? "DELIVERED_SMTP" : "DELIVERED_IN_APP_" + emailProvider.providerName());
        n = notifications.save(n);

        NotificationResponse dto = toResponse(n);
        if (user != null) {
            try {
                messaging.convertAndSend("/topic/user/" + user.getId() + "/notifications", dto);
            } catch (Exception ex) {
                log.debug("WebSocket notification broadcast skipped: {}", ex.getMessage());
            }
        }
        return dto;
    }

    public PageResponse<NotificationResponse> listForUser(User user, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        Page<Notification> result = notifications.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
        if (result.isEmpty()) {
            result = notifications.findByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail(), pageable);
        }
        return new PageResponse<>(
            result.getContent().stream().map(this::toResponse).toList(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isLast()
        );
    }

    public long unreadCount(User user) {
        return notifications.countByUserIdAndReadStatusFalse(user.getId());
    }

    @Transactional
    public NotificationResponse markRead(Long notificationId, User user) {
        Notification n = notifications.findById(notificationId)
            .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (n.getUser() != null && !n.getUser().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new ResourceNotFoundException("Notification not found");
        }
        n.setReadStatus(true);
        return toResponse(notifications.save(n));
    }

    @Transactional
    public int markAllRead(User user) {
        return notifications.markAllReadForUser(user.getId());
    }

    @Scheduled(fixedDelayString = "${app.notifications.reminder-poll-ms:300000}")
    @Transactional
    public void sendUpcomingReminders() {
        try {
            LocalDate today = LocalDate.now();
            LocalTime now = LocalTime.now();
            LocalTime cutoff = now.plusMinutes(reminderMinutes);
            List<Appointment> candidates = appointments.findWaitingWithTimeForDate(today);
            for (Appointment a : candidates) {
                LocalTime t = a.getAppointmentTime();
                if (t != null && !t.isBefore(now) && !t.isAfter(cutoff)) {
                    if (!notifications.existsByAppointmentIdAndType(a.getId(), NotificationType.APPOINTMENT_REMINDER)) {
                        notify(
                            a.getUser(),
                            a.getEmail(),
                            a,
                            NotificationType.APPOINTMENT_REMINDER,
                            "Upcoming Appointment Reminder",
                            String.format(
                                "Reminder: Your %s appointment (%s, Queue #%03d) is scheduled for today at %s.",
                                a.getServiceName(),
                                a.getReferenceCode(),
                                a.getQueueNumber(),
                                t
                            )
                        );
                    }
                }
            }
        } catch (Exception ex) {
            log.debug("Reminder scheduler skipped this cycle: {}", ex.getMessage());
        }
    }

    public NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
            n.getId(),
            n.getAppointment() == null ? null : n.getAppointment().getId(),
            n.getType().name(),
            n.getTitle(),
            n.getMessage(),
            n.getChannel(),
            n.isSent(),
            n.isReadStatus(),
            n.getDeliveryStatus(),
            n.getCreatedAt(),
            n.getSentAt()
        );
    }
}
