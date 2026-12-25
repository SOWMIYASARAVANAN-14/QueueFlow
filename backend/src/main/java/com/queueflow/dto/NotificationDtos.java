package com.queueflow.dto;

import java.time.Instant;

public record NotificationDtos() {
    public record NotificationResponse(
        Long id,
        Long appointmentId,
        String type,
        String title,
        String message,
        String channel,
        boolean sent,
        boolean read,
        String deliveryStatus,
        Instant createdAt,
        Instant sentAt
    ) {}

    public record UnreadCountResponse(
        long unreadCount
    ) {}
}
