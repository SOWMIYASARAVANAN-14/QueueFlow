package com.queueflow.service;

import com.queueflow.dto.ServiceDtos.*;
import com.queueflow.entity.AppointmentStatus;
import com.queueflow.entity.Availability;
import com.queueflow.entity.ServiceOffering;
import com.queueflow.entity.User;
import com.queueflow.exception.BadRequestException;
import com.queueflow.exception.ConflictException;
import com.queueflow.exception.ResourceNotFoundException;
import com.queueflow.repository.AppointmentRepository;
import com.queueflow.repository.AvailabilityRepository;
import com.queueflow.repository.ServiceOfferingRepository;
import com.queueflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
public class ServiceCatalogService {

    private static final Set<AppointmentStatus> INACTIVE_STATUSES =
        EnumSet.of(AppointmentStatus.CANCELLED, AppointmentStatus.SKIPPED);

    private final ServiceOfferingRepository services;
    private final AvailabilityRepository availabilities;
    private final AppointmentRepository appointments;
    private final UserRepository users;

    public ServiceCatalogService(
        ServiceOfferingRepository services,
        AvailabilityRepository availabilities,
        AppointmentRepository appointments,
        UserRepository users
    ) {
        this.services = services;
        this.availabilities = availabilities;
        this.appointments = appointments;
        this.users = users;
    }

    public List<ServiceResponse> listServices(boolean includeInactive) {
        List<ServiceOffering> list = includeInactive
            ? services.findAllByOrderByCategoryAscNameAsc()
            : services.findByActiveTrueOrderByCategoryAscNameAsc();
        return list.stream().map(this::toResponse).toList();
    }

    public ServiceResponse getService(Long id) {
        return toResponse(findEntity(id));
    }

    public ServiceOffering findEntity(Long id) {
        return services.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
    }

    @Transactional
    public ServiceResponse createService(ServiceRequest req) {
        String name = req.name().trim();
        if (services.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A service with this name already exists.");
        }
        ServiceOffering s = new ServiceOffering();
        applyRequest(s, req);
        s.setActive(req.active() == null || req.active());
        s = services.save(s);

        // Seed default weekday availability (Mon-Sat, 09:00-17:00) for newly created services
        for (DayOfWeek day : List.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
        )) {
            Availability a = new Availability();
            a.setService(s);
            a.setDayOfWeek(day);
            a.setStartTime(LocalTime.of(9, 0));
            a.setEndTime(LocalTime.of(17, 0));
            a.setSlotDurationMinutes(30);
            a.setMaxBookingsPerSlot(s.getMaxCapacityPerSlot());
            a.setActive(true);
            availabilities.save(a);
        }
        return toResponse(s);
    }

    @Transactional
    public ServiceResponse updateService(Long id, ServiceRequest req) {
        ServiceOffering s = findEntity(id);
        String newName = req.name().trim();
        if (!s.getName().equalsIgnoreCase(newName) && services.existsByNameIgnoreCase(newName)) {
            throw new ConflictException("Another service with this name already exists.");
        }
        applyRequest(s, req);
        if (req.active() != null) {
            s.setActive(req.active());
        }
        return toResponse(services.save(s));
    }

    @Transactional
    public ServiceResponse setServiceActive(Long id, boolean active) {
        ServiceOffering s = findEntity(id);
        s.setActive(active);
        return toResponse(services.save(s));
    }

    public List<AvailabilityResponse> getAvailabilities(Long serviceId) {
        findEntity(serviceId);
        return availabilities.findByServiceIdOrderByDayOfWeekAscStartTimeAsc(serviceId).stream()
            .map(this::toAvailabilityResponse)
            .toList();
    }

    @Transactional
    public AvailabilityResponse addAvailability(Long serviceId, AvailabilityRequest req) {
        ServiceOffering service = findEntity(serviceId);
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("End time must be after start time.");
        }
        Availability a = new Availability();
        a.setService(service);
        a.setDayOfWeek(req.dayOfWeek());
        a.setStartTime(req.startTime());
        a.setEndTime(req.endTime());
        a.setSlotDurationMinutes(req.slotDurationMinutes());
        a.setMaxBookingsPerSlot(req.maxBookingsPerSlot());
        a.setActive(req.active() == null || req.active());
        return toAvailabilityResponse(availabilities.save(a));
    }

    @Transactional
    public void deleteAvailability(Long availabilityId) {
        if (!availabilities.existsById(availabilityId)) {
            throw new ResourceNotFoundException("Availability window not found.");
        }
        availabilities.deleteById(availabilityId);
    }

    public ServiceSlotsResponse getAvailableSlots(Long serviceId, LocalDate date) {
        ServiceOffering service = findEntity(serviceId);
        if (date.isBefore(LocalDate.now())) {
            throw new BadRequestException("Cannot query appointment slots for a past date.");
        }
        List<Availability> windows = availabilities
            .findByServiceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(serviceId, date.getDayOfWeek());

        List<TimeSlotResponse> slots = new ArrayList<>();
        LocalTime now = LocalTime.now();
        boolean isToday = date.equals(LocalDate.now());

        for (Availability w : windows) {
            int step = Math.max(5, w.getSlotDurationMinutes());
            int capacity = Math.max(1, w.getMaxBookingsPerSlot());
            LocalTime cursor = w.getStartTime();
            while (cursor.plusMinutes(step).compareTo(w.getEndTime()) <= 0) {
                boolean isPast = isToday && !cursor.isAfter(now);
                long booked = appointments.countActiveBookingsForSlot(serviceId, date, cursor, INACTIVE_STATUSES);
                int remaining = (int) Math.max(0, capacity - booked);
                boolean available = !isPast && service.isActive() && remaining > 0;
                slots.add(new TimeSlotResponse(date, cursor, capacity, booked, remaining, available));
                cursor = cursor.plusMinutes(step);
            }
        }
        return new ServiceSlotsResponse(service.getId(), service.getName(), date, service.getDurationMinutes(), slots);
    }

    public int resolveSlotCapacity(ServiceOffering service, LocalDate date, LocalTime time) {
        if (time == null) return Integer.MAX_VALUE;
        List<Availability> windows = availabilities
            .findByServiceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(service.getId(), date.getDayOfWeek());
        for (Availability w : windows) {
            if (!time.isBefore(w.getStartTime()) && time.isBefore(w.getEndTime())) {
                return Math.max(1, w.getMaxBookingsPerSlot());
            }
        }
        return Math.max(1, service.getMaxCapacityPerSlot());
    }

    private void applyRequest(ServiceOffering s, ServiceRequest req) {
        s.setName(req.name().trim());
        s.setCategory(req.category().trim());
        s.setDescription(req.description() == null ? null : req.description().trim());
        s.setDurationMinutes(req.durationMinutes());
        s.setMaxCapacityPerSlot(req.maxCapacityPerSlot());
        s.setFeeAmount(req.feeAmount() == null ? BigDecimal.ZERO : req.feeAmount());
        if (req.assignedStaffId() != null) {
            User staff = users.findById(req.assignedStaffId())
                .orElseThrow(() -> new ResourceNotFoundException("Assigned staff member not found."));
            s.setAssignedStaff(staff);
        } else {
            s.setAssignedStaff(null);
        }
    }

    public ServiceResponse toResponse(ServiceOffering s) {
        User staff = s.getAssignedStaff();
        return new ServiceResponse(
            s.getId(),
            s.getName(),
            s.getCategory(),
            s.getDescription(),
            s.getDurationMinutes(),
            s.getMaxCapacityPerSlot(),
            s.getFeeAmount(),
            s.isActive(),
            staff == null ? null : staff.getId(),
            staff == null ? null : staff.getFullName(),
            s.getCreatedAt(),
            s.getUpdatedAt()
        );
    }

    public AvailabilityResponse toAvailabilityResponse(Availability a) {
        return new AvailabilityResponse(
            a.getId(),
            a.getService().getId(),
            a.getDayOfWeek(),
            a.getStartTime(),
            a.getEndTime(),
            a.getSlotDurationMinutes(),
            a.getMaxBookingsPerSlot(),
            a.isActive()
        );
    }
}
