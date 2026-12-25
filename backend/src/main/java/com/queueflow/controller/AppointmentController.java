package com.queueflow.controller;

import com.queueflow.dto.AppointmentDtos.AppointmentResponse;
import com.queueflow.dto.AppointmentDtos.CancelAppointmentRequest;
import com.queueflow.dto.AppointmentDtos.RescheduleAppointmentRequest;
import com.queueflow.dto.AppointmentDtos.UpdateAppointmentStatusRequest;
import com.queueflow.dto.CreateAppointmentRequest;
import com.queueflow.dto.PageResponse;
import com.queueflow.entity.AppointmentStatus;
import com.queueflow.security.CurrentUserService;
import com.queueflow.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Appointments", description = "Appointment booking, rescheduling, cancellation, and listing")
public class AppointmentController {

    private final AppointmentService service;
    private final CurrentUserService currentUser;

    public AppointmentController(AppointmentService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/health")
    @Operation(summary = "API health check")
    public Map<String, Object> health() {
        return Map.of(
            "application", "QueueFlow",
            "status", "UP",
            "version", "2.0.0",
            "timestamp", Instant.now().toString()
        );
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book a new appointment (prevents double booking and assigns queue number)")
    public AppointmentResponse create(@Valid @RequestBody CreateAppointmentRequest request) {
        return service.create(request, currentUser.requireCurrentUser());
    }

    @GetMapping("/appointments")
    @Operation(summary = "List appointments for a given date (scoped by role)")
    public List<AppointmentResponse> list(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        LocalDate target = date == null ? LocalDate.now() : date;
        return service.list(target, currentUser.requireCurrentUser());
    }

    @GetMapping("/appointments/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'CUSTOMER')")
    @Operation(summary = "Filter and paginate appointments")
    public PageResponse<AppointmentResponse> search(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Long serviceId,
        @RequestParam(required = false) Long staffId,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.search(date, status, serviceId, staffId, search, page, size, currentUser.requireCurrentUser());
    }

    @GetMapping("/appointments/mine")
    @Operation(summary = "List authenticated customer's own appointments")
    public PageResponse<AppointmentResponse> mine(
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.listMine(currentUser.requireCurrentUser(), status, page, size);
    }

    @GetMapping("/appointments/{id}")
    @Operation(summary = "Get appointment details")
    public AppointmentResponse getById(@PathVariable Long id) {
        return service.getById(id, currentUser.requireCurrentUser());
    }

    @PatchMapping("/appointments/{id}/status")
    @Operation(summary = "Update appointment status")
    public AppointmentResponse updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody UpdateAppointmentStatusRequest body
    ) {
        AppointmentStatus status = AppointmentStatus.valueOf(body.status().trim().toUpperCase());
        return service.updateStatus(id, status, body.reason(), currentUser.requireCurrentUser());
    }

    @PostMapping("/appointments/{id}/cancel")
    @Operation(summary = "Cancel an appointment")
    public AppointmentResponse cancel(
        @PathVariable Long id,
        @RequestBody(required = false) CancelAppointmentRequest body
    ) {
        String reason = body == null ? null : body.reason();
        return service.cancel(id, reason, currentUser.requireCurrentUser());
    }

    @PutMapping("/appointments/{id}/reschedule")
    @Operation(summary = "Reschedule an appointment to a new date/time")
    public AppointmentResponse reschedule(
        @PathVariable Long id,
        @Valid @RequestBody RescheduleAppointmentRequest request
    ) {
        return service.reschedule(id, request, currentUser.requireCurrentUser());
    }
}
