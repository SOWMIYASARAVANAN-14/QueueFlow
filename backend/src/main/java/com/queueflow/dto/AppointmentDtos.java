package com.queueflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentDtos() {
    public record AppointmentResponse(
        Long id,
        String referenceCode,
        String customerName,
        String email,
        String phone,
        Long userId,
        Long serviceId,
        String serviceName,
        Long staffId,
        String staffName,
        LocalDate appointmentDate,
        LocalTime appointmentTime,
        String notes,
        String status,
        Integer queueNumber,
        Integer queuePosition,
        Integer estimatedWaitMinutes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        LocalDateTime cancelledAt,
        String cancellationReason
    ) {}

    public record UpdateAppointmentStatusRequest(
        @NotBlank(message = "Status is required") String status,
        @Size(max = 300) String reason
    ) {}

    public record RescheduleAppointmentRequest(
        @NotNull(message = "New appointment date is required") LocalDate appointmentDate,
        LocalTime appointmentTime,
        @Size(max = 500) String notes
    ) {}

    public record CancelAppointmentRequest(
        @Size(max = 300) String reason
    ) {}
}
