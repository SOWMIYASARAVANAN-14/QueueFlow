package com.queueflow.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record QueueDtos() {
    public record QueueEntryResponse(
        Long id,
        Long appointmentId,
        String referenceCode,
        String customerName,
        String email,
        Long serviceId,
        String serviceName,
        LocalDate queueDate,
        LocalTime appointmentTime,
        Integer queueNumber,
        Integer queuePosition,
        String status,
        Integer estimatedWaitMinutes,
        Instant calledAt,
        Instant startedAt,
        Instant completedAt,
        Instant skippedAt,
        Instant updatedAt
    ) {}

    public record QueueBoardResponse(
        LocalDate date,
        Long serviceId,
        String serviceName,
        QueueEntryResponse currentlyServing,
        List<QueueEntryResponse> waiting,
        List<QueueEntryResponse> serving,
        List<QueueEntryResponse> completed,
        List<QueueEntryResponse> skipped,
        List<QueueEntryResponse> cancelled,
        int totalCount,
        int waitingCount,
        int servingCount,
        int completedCount,
        int skippedCount,
        int cancelledCount,
        int averageWaitMinutes,
        Instant generatedAt
    ) {}

    public record QueueEventMessage(
        String eventType,
        LocalDate date,
        Long serviceId,
        Long appointmentId,
        Integer queueNumber,
        String status,
        QueueBoardResponse board,
        Instant timestamp
    ) {}
}
