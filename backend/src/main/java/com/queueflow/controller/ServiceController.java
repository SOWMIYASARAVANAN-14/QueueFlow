package com.queueflow.controller;

import com.queueflow.dto.ServiceDtos.*;
import com.queueflow.service.ServiceCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Services & Availability", description = "Service catalog, availability schedules, and open slot discovery")
public class ServiceController {

    private final ServiceCatalogService serviceCatalog;

    public ServiceController(ServiceCatalogService serviceCatalog) {
        this.serviceCatalog = serviceCatalog;
    }

    @GetMapping("/services")
    @Operation(summary = "List available services (public returns active services only)")
    public List<ServiceResponse> list(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return serviceCatalog.listServices(includeInactive);
    }

    @GetMapping("/services/{id}")
    @Operation(summary = "Get service details")
    public ServiceResponse get(@PathVariable Long id) {
        return serviceCatalog.getService(id);
    }

    @GetMapping("/services/{id}/slots")
    @Operation(summary = "Get available appointment time slots for a service and date")
    public ServiceSlotsResponse slots(
        @PathVariable Long id,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return serviceCatalog.getAvailableSlots(id, date);
    }

    @PostMapping("/services")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new service (ADMIN)")
    public ServiceResponse create(@Valid @RequestBody ServiceRequest request) {
        return serviceCatalog.createService(request);
    }

    @PutMapping("/services/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Update a service (ADMIN/STAFF)")
    public ServiceResponse update(@PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return serviceCatalog.updateService(id, request);
    }

    @PatchMapping("/services/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate or deactivate a service (ADMIN)")
    public ServiceResponse toggleActive(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return serviceCatalog.setServiceActive(id, active);
    }

    @DeleteMapping("/services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Deactivate a service safely without deleting appointment history (ADMIN)")
    public ServiceResponse deactivate(@PathVariable Long id) {
        return serviceCatalog.setServiceActive(id, false);
    }

    @GetMapping("/services/{id}/availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "List availability windows for a service")
    public List<AvailabilityResponse> getAvailability(@PathVariable Long id) {
        return serviceCatalog.getAvailabilities(id);
    }

    @PostMapping("/services/{id}/availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add an availability window for a service")
    public AvailabilityResponse addAvailability(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return serviceCatalog.addAvailability(id, request);
    }

    @DeleteMapping("/availability/{availabilityId}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an availability window (ADMIN)")
    public void deleteAvailability(@PathVariable Long availabilityId) {
        serviceCatalog.deleteAvailability(availabilityId);
    }
}
