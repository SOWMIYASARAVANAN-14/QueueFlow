package com.queueflow.controller;

import com.queueflow.dto.QueueDtos.QueueBoardResponse;
import com.queueflow.dto.QueueDtos.QueueEntryResponse;
import com.queueflow.entity.QueueStatus;
import com.queueflow.service.QueueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/queue")
@Tag(name = "Live Queue", description = "Real-time queue board, live tracking, and staff queue controls")
public class QueueController {

    private final QueueService queueService;

    public QueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    @GetMapping("/board")
    @Operation(summary = "Get the live queue board for a date and optional service")
    public QueueBoardResponse board(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required = false) Long serviceId
    ) {
        return queueService.getBoard(date == null ? LocalDate.now() : date, serviceId);
    }

    @GetMapping("/appointments/{appointmentId}")
    @Operation(summary = "Get live queue entry for an appointment")
    public QueueEntryResponse entry(@PathVariable Long appointmentId) {
        return queueService.getEntryByAppointment(appointmentId);
    }

    @PostMapping("/appointments/{appointmentId}/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Start serving a queued customer (STAFF/ADMIN)")
    public QueueEntryResponse start(@PathVariable Long appointmentId) {
        return queueService.transitionStatus(appointmentId, QueueStatus.SERVING, null);
    }

    @PostMapping("/appointments/{appointmentId}/complete")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Mark a customer's service as completed (STAFF/ADMIN)")
    public QueueEntryResponse complete(@PathVariable Long appointmentId) {
        return queueService.transitionStatus(appointmentId, QueueStatus.COMPLETED, null);
    }

    @PostMapping("/appointments/{appointmentId}/skip")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Skip a customer who is not present (STAFF/ADMIN)")
    public QueueEntryResponse skip(
        @PathVariable Long appointmentId,
        @RequestBody(required = false) Map<String, String> body
    ) {
        return queueService.transitionStatus(appointmentId, QueueStatus.SKIPPED, body == null ? null : body.get("reason"));
    }

    @PostMapping("/appointments/{appointmentId}/recall")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Return a skipped customer to WAITING status (STAFF/ADMIN)")
    public QueueEntryResponse recall(@PathVariable Long appointmentId) {
        return queueService.transitionStatus(appointmentId, QueueStatus.WAITING, null);
    }

    @PostMapping("/appointments/{appointmentId}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Cancel a queue entry (STAFF/ADMIN)")
    public QueueEntryResponse cancel(
        @PathVariable Long appointmentId,
        @RequestBody(required = false) Map<String, String> body
    ) {
        return queueService.transitionStatus(appointmentId, QueueStatus.CANCELLED, body == null ? null : body.get("reason"));
    }
}
