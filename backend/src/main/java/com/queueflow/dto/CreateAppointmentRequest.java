package com.queueflow.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record CreateAppointmentRequest(
    @Size(max = 100) String customerName,
    @Email(message = "Provide a valid email") @Size(max = 160) String email,
    @Size(max = 30) String phone,
    Long serviceId,
    @Size(max = 100) String serviceName,
    @NotNull(message = "Appointment date is required") LocalDate appointmentDate,
    LocalTime appointmentTime,
    @Size(max = 500) String notes,
    Long staffId
) {}
