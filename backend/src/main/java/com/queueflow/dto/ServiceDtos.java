package com.queueflow.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ServiceDtos() {
    public record ServiceRequest(
        @NotBlank(message = "Service name is required") @Size(max = 100) String name,
        @NotBlank(message = "Category is required") @Size(max = 60) String category,
        @Size(max = 500) String description,
        @NotNull @Min(5) @Max(480) Integer durationMinutes,
        @NotNull @Min(1) @Max(100) Integer maxCapacityPerSlot,
        @DecimalMin("0.00") BigDecimal feeAmount,
        Long assignedStaffId,
        Boolean active
    ) {}

    public record ServiceResponse(
        Long id,
        String name,
        String category,
        String description,
        Integer durationMinutes,
        Integer maxCapacityPerSlot,
        BigDecimal feeAmount,
        boolean active,
        Long assignedStaffId,
        String assignedStaffName,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record AvailabilityRequest(
        @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotNull @Min(5) @Max(240) Integer slotDurationMinutes,
        @NotNull @Min(1) @Max(100) Integer maxBookingsPerSlot,
        Boolean active
    ) {}

    public record AvailabilityResponse(
        Long id,
        Long serviceId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        Integer slotDurationMinutes,
        Integer maxBookingsPerSlot,
        boolean active
    ) {}

    public record TimeSlotResponse(
        LocalDate date,
        LocalTime time,
        int capacity,
        long booked,
        int remaining,
        boolean available
    ) {}

    public record ServiceSlotsResponse(
        Long serviceId,
        String serviceName,
        LocalDate date,
        Integer durationMinutes,
        List<TimeSlotResponse> slots
    ) {}
}
