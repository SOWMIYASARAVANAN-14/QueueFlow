package com.queueflow.service;

import com.queueflow.dto.AppointmentDtos.AppointmentResponse;
import com.queueflow.dto.AppointmentDtos.RescheduleAppointmentRequest;
import com.queueflow.dto.CreateAppointmentRequest;
import com.queueflow.dto.PageResponse;
import com.queueflow.entity.*;
import com.queueflow.exception.BadRequestException;
import com.queueflow.exception.ConflictException;
import com.queueflow.exception.ForbiddenException;
import com.queueflow.exception.ResourceNotFoundException;
import com.queueflow.repository.AppointmentRepository;
import com.queueflow.repository.QueueEntryRepository;
import com.queueflow.repository.ServiceOfferingRepository;
import com.queueflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class AppointmentService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);
    private static final Set<AppointmentStatus> INACTIVE_STATUSES =
        EnumSet.of(AppointmentStatus.CANCELLED, AppointmentStatus.SKIPPED);

    private final AppointmentRepository repository;
    private final ServiceOfferingRepository services;
    private final ServiceCatalogService serviceCatalog;
    private final UserRepository users;
    private final QueueEntryRepository queueEntries;
    private final QueueService queueService;
    private final NotificationService notifications;
    private final int cancellationCutoffMinutes;

    public AppointmentService(
        AppointmentRepository repository,
        ServiceOfferingRepository services,
        ServiceCatalogService serviceCatalog,
        UserRepository users,
        QueueEntryRepository queueEntries,
        QueueService queueService,
        NotificationService notifications,
        @Value("${app.appointments.cancellation-cutoff-minutes:30}") int cancellationCutoffMinutes
    ) {
        this.repository = repository;
        this.services = services;
        this.serviceCatalog = serviceCatalog;
        this.users = users;
        this.queueEntries = queueEntries;
        this.queueService = queueService;
        this.notifications = notifications;
        this.cancellationCutoffMinutes = cancellationCutoffMinutes;
    }

    @Transactional
    public AppointmentResponse create(CreateAppointmentRequest request, User actor) {
        LocalDate date = request.appointmentDate();
        LocalTime time = request.appointmentTime();
        validateDateTimeNotInPast(date, time);

        // Resolve customer details safely based on role
        String customerName;
        String email;
        String phone = trimToNull(request.phone());
        User owner = null;

        if (actor.getRole() == Role.CUSTOMER) {
            owner = actor;
            customerName = actor.getFullName();
            email = actor.getEmail().toLowerCase();
            if (phone == null) phone = actor.getPhone();
        } else {
            customerName = (request.customerName() != null && !request.customerName().isBlank())
                ? request.customerName().trim() : actor.getFullName();
            email = (request.email() != null && !request.email().isBlank())
                ? request.email().trim().toLowerCase() : actor.getEmail().toLowerCase();
            owner = users.findByEmailIgnoreCase(email).orElse(null);
        }

        // Resolve service offering with pessimistic write lock to prevent concurrent double-booking
        ServiceOffering serviceOffering = resolveServiceForUpdate(request.serviceId(), request.serviceName());
        String serviceName = serviceOffering != null
            ? serviceOffering.getName()
            : requireServiceName(request.serviceName());

        if (serviceOffering != null) {
            if (!serviceOffering.isActive()) {
                throw new BadRequestException("Selected service is currently unavailable.");
            }
            if (time != null) {
                if (repository.existsDuplicateBooking(email, serviceOffering.getId(), date, time, INACTIVE_STATUSES)) {
                    throw new ConflictException("You already have an appointment booked for this service and time slot.");
                }
                int capacity = serviceCatalog.resolveSlotCapacity(serviceOffering, date, time);
                long booked = repository.countActiveBookingsForSlot(serviceOffering.getId(), date, time, INACTIVE_STATUSES);
                if (booked >= capacity) {
                    throw new ConflictException("This time slot is fully booked. Please select another slot.");
                }
            }
        }

        // Resolve assigned staff
        User assignedStaff = null;
        if (request.staffId() != null) {
            assignedStaff = users.findById(request.staffId())
                .filter(u -> u.getRole() == Role.STAFF || u.getRole() == Role.ADMIN)
                .orElseThrow(() -> new BadRequestException("Assigned staff member not found."));
        } else if (serviceOffering != null && serviceOffering.getAssignedStaff() != null) {
            assignedStaff = serviceOffering.getAssignedStaff();
        }

        int queueNumber = queueService.allocateNextQueueNumber(date);

        Appointment a = new Appointment();
        a.setCustomerName(customerName);
        a.setEmail(email);
        a.setPhone(phone);
        a.setService(serviceOffering);
        a.setServiceName(serviceName);
        a.setStaff(assignedStaff);
        a.setUser(owner);
        a.setAppointmentDate(date);
        a.setAppointmentTime(time);
        a.setNotes(trimToNull(request.notes()));
        a.setStatus(AppointmentStatus.WAITING);
        a.setQueueNumber(queueNumber);
        a.setReferenceCode(generateTempRef());
        a = repository.saveAndFlush(a);
        a.setReferenceCode(String.format("QF-%s-%04d", date.toString().replace("-", ""), a.getId()));
        a = repository.save(a);

        QueueEntry qe = queueService.createEntryForAppointment(a);

        notifications.notify(
            owner,
            email,
            a,
            NotificationType.APPOINTMENT_CONFIRMED,
            "Appointment Confirmed",
            String.format(
                "Your %s appointment on %s%s is confirmed. Reference: %s, Queue #%03d.",
                serviceName,
                date,
                time == null ? "" : " at " + time,
                a.getReferenceCode(),
                queueNumber
            )
        );

        queueService.broadcastQueueUpdate(
            "APPOINTMENT_CREATED",
            date,
            serviceOffering == null ? null : serviceOffering.getId(),
            a.getId(),
            queueNumber,
            "WAITING"
        );

        log.info("Appointment booked id={} ref={} queue={} date={} service={}",
            a.getId(), a.getReferenceCode(), queueNumber, date, serviceName);

        return toResponse(a, qe);
    }

    public List<AppointmentResponse> list(LocalDate date, User actor) {
        if (actor.getRole() == Role.CUSTOMER) {
            return repository.findByAppointmentDateOrderByQueueNumberAsc(date).stream()
                .filter(a -> belongsToUser(a, actor))
                .map(this::toResponseWithQueue)
                .toList();
        }
        return repository.findByAppointmentDateOrderByQueueNumberAsc(date).stream()
            .map(this::toResponseWithQueue)
            .toList();
    }

    public PageResponse<AppointmentResponse> search(
        LocalDate date,
        String statusStr,
        Long serviceId,
        Long staffId,
        String search,
        int page,
        int size,
        User actor
    ) {
        AppointmentStatus status = parseStatusNullable(statusStr);
        PageRequest pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Direction.ASC, "appointmentDate", "queueNumber")
        );

        Page<Appointment> result;
        if (actor.getRole() == Role.CUSTOMER) {
            result = (status == null)
                ? repository.findCustomerAppointmentsAll(actor.getId(), actor.getEmail(), pageable)
                : repository.findCustomerAppointmentsByStatus(actor.getId(), actor.getEmail(), status, pageable);
        } else {
            String term = search == null ? "" : search.trim().toLowerCase();
            Specification<Appointment> spec = (root, query, cb) -> {
                List<Predicate> preds = new ArrayList<>();
                if (date != null) preds.add(cb.equal(root.get("appointmentDate"), date));
                if (status != null) preds.add(cb.equal(root.get("status"), status));
                if (serviceId != null) preds.add(cb.equal(root.get("service").get("id"), serviceId));
                if (staffId != null) preds.add(cb.equal(root.get("staff").get("id"), staffId));
                if (!term.isEmpty()) {
                    String pattern = "%" + term + "%";
                    preds.add(cb.or(
                        cb.like(cb.lower(root.get("customerName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("serviceName")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("referenceCode"), "")), pattern)
                    ));
                }
                return cb.and(preds.toArray(new Predicate[0]));
            };
            result = repository.findAll(spec, pageable);
        }

        return new PageResponse<>(
            result.getContent().stream().map(this::toResponseWithQueue).toList(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isLast()
        );
    }

    public PageResponse<AppointmentResponse> listMine(User actor, String statusStr, int page, int size) {
        AppointmentStatus status = parseStatusNullable(statusStr);
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        Page<Appointment> result = (status == null)
            ? repository.findCustomerAppointmentsAll(actor.getId(), actor.getEmail(), pageable)
            : repository.findCustomerAppointmentsByStatus(actor.getId(), actor.getEmail(), status, pageable);
        return new PageResponse<>(
            result.getContent().stream().map(this::toResponseWithQueue).toList(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isLast()
        );
    }

    public AppointmentResponse getById(Long id, User actor) {
        Appointment a = findEntity(id);
        if (actor.getRole() == Role.CUSTOMER && !belongsToUser(a, actor)) {
            throw new ForbiddenException("You can only view your own appointments.");
        }
        return toResponseWithQueue(a);
    }

    @Transactional
    public AppointmentResponse updateStatus(Long id, AppointmentStatus status, String reason, User actor) {
        Appointment a = findEntity(id);
        if (actor.getRole() == Role.CUSTOMER) {
            if (!belongsToUser(a, actor)) {
                throw new ForbiddenException("You can only cancel your own appointments.");
            }
            if (status != AppointmentStatus.CANCELLED) {
                throw new ForbiddenException("Customers may only cancel appointments.");
            }
            enforceCancellationRule(a);
        }

        queueService.transitionStatus(id, QueueStatus.valueOf(status.name()), reason);
        Appointment refreshed = findEntity(id);

        if (status == AppointmentStatus.CANCELLED) {
            notifications.notify(
                refreshed.getUser(),
                refreshed.getEmail(),
                refreshed,
                NotificationType.APPOINTMENT_CANCELLED,
                "Appointment Cancelled",
                String.format("Your %s appointment (%s, Queue #%03d) on %s has been cancelled.%s",
                    refreshed.getServiceName(),
                    refreshed.getReferenceCode(),
                    refreshed.getQueueNumber(),
                    refreshed.getAppointmentDate(),
                    (reason != null && !reason.isBlank()) ? " Reason: " + reason.trim() : "")
            );
        }
        return toResponseWithQueue(refreshed);
    }

    @Transactional
    public AppointmentResponse cancel(Long id, String reason, User actor) {
        return updateStatus(id, AppointmentStatus.CANCELLED, reason, actor);
    }

    @Transactional
    public AppointmentResponse reschedule(Long id, RescheduleAppointmentRequest req, User actor) {
        Appointment a = findEntity(id);
        if (actor.getRole() == Role.CUSTOMER && !belongsToUser(a, actor)) {
            throw new ForbiddenException("You can only reschedule your own appointments.");
        }
        if (a.getStatus() != AppointmentStatus.WAITING && a.getStatus() != AppointmentStatus.SKIPPED) {
            throw new BadRequestException("Only WAITING or SKIPPED appointments can be rescheduled.");
        }

        LocalDate newDate = req.appointmentDate();
        LocalTime newTime = req.appointmentTime();
        validateDateTimeNotInPast(newDate, newTime);

        ServiceOffering service = a.getService() != null
            ? services.findByIdForUpdate(a.getService().getId()).orElse(a.getService())
            : null;

        if (service != null && newTime != null) {
            if (repository.existsDuplicateBookingExcluding(a.getEmail(), service.getId(), newDate, newTime, INACTIVE_STATUSES, a.getId())) {
                throw new ConflictException("You already have an appointment booked for this service and time slot.");
            }
            int capacity = serviceCatalog.resolveSlotCapacity(service, newDate, newTime);
            long booked = repository.countActiveBookingsForSlot(service.getId(), newDate, newTime, INACTIVE_STATUSES);
            if (booked >= capacity) {
                throw new ConflictException("The selected time slot is fully booked.");
            }
        }

        LocalDate oldDate = a.getAppointmentDate();
        boolean dateChanged = !oldDate.equals(newDate);
        a.setAppointmentDate(newDate);
        a.setAppointmentTime(newTime);
        if (req.notes() != null) {
            a.setNotes(trimToNull(req.notes()));
        }
        a.setStatus(AppointmentStatus.WAITING);
        if (dateChanged) {
            a.setQueueNumber(queueService.allocateNextQueueNumber(newDate));
        }
        a = repository.save(a);
        queueService.syncRescheduledEntry(a, oldDate);

        notifications.notify(
            a.getUser(),
            a.getEmail(),
            a,
            NotificationType.APPOINTMENT_RESCHEDULED,
            "Appointment Rescheduled",
            String.format("Your %s appointment (%s) has been rescheduled to %s%s. Queue #%03d.",
                a.getServiceName(),
                a.getReferenceCode(),
                newDate,
                newTime == null ? "" : " at " + newTime,
                a.getQueueNumber())
        );

        return toResponseWithQueue(a);
    }

    public long count(LocalDate date, AppointmentStatus status) {
        return repository.countByAppointmentDateAndStatus(date, status);
    }

    public Appointment findEntity(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
    }

    private void validateDateTimeNotInPast(LocalDate date, LocalTime time) {
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new BadRequestException("Appointment date cannot be in the past.");
        }
        if (date.equals(today) && time != null && time.isBefore(LocalTime.now())) {
            throw new BadRequestException("Appointment time cannot be in the past.");
        }
    }

    private void enforceCancellationRule(Appointment a) {
        if (a.getStatus() == AppointmentStatus.COMPLETED || a.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BadRequestException("This appointment cannot be cancelled in its current status.");
        }
        if (a.getStatus() == AppointmentStatus.SERVING) {
            throw new BadRequestException("Cannot cancel an appointment that is currently being served.");
        }
        if (a.getAppointmentTime() != null) {
            LocalDateTime scheduled = LocalDateTime.of(a.getAppointmentDate(), a.getAppointmentTime());
            long minutesUntil = Duration.between(LocalDateTime.now(), scheduled).toMinutes();
            if (minutesUntil < cancellationCutoffMinutes && minutesUntil >= 0) {
                throw new BadRequestException(
                    "Appointments must be cancelled at least " + cancellationCutoffMinutes + " minutes before the scheduled time."
                );
            }
        }
    }

    private ServiceOffering resolveServiceForUpdate(Long serviceId, String serviceName) {
        if (serviceId != null) {
            return services.findByIdForUpdate(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected service was not found."));
        }
        if (serviceName != null && !serviceName.isBlank()) {
            return services.findByNameIgnoreCase(serviceName.trim())
                .flatMap(s -> services.findByIdForUpdate(s.getId()))
                .orElse(null);
        }
        return null;
    }

    private String requireServiceName(String serviceName) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new BadRequestException("Please select a service.");
        }
        return serviceName.trim();
    }

    private boolean belongsToUser(Appointment a, User actor) {
        if (a.getUser() != null && a.getUser().getId().equals(actor.getId())) return true;
        return a.getEmail() != null && a.getEmail().equalsIgnoreCase(actor.getEmail());
    }

    private AppointmentStatus parseStatusNullable(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return AppointmentStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status filter.");
        }
    }

    public AppointmentResponse toResponseWithQueue(Appointment a) {
        QueueEntry qe = queueEntries.findByAppointmentId(a.getId()).orElse(null);
        return toResponse(a, qe);
    }

    public AppointmentResponse toResponse(Appointment a, QueueEntry qe) {
        return new AppointmentResponse(
            a.getId(),
            a.getReferenceCode(),
            a.getCustomerName(),
            a.getEmail(),
            a.getPhone(),
            a.getUser() == null ? null : a.getUser().getId(),
            a.getService() == null ? null : a.getService().getId(),
            a.getServiceName(),
            a.getStaff() == null ? null : a.getStaff().getId(),
            a.getStaff() == null ? null : a.getStaff().getFullName(),
            a.getAppointmentDate(),
            a.getAppointmentTime(),
            a.getNotes(),
            a.getStatus().name(),
            a.getQueueNumber(),
            qe == null ? 0 : qe.getQueuePosition(),
            qe == null ? 0 : qe.getEstimatedWaitMinutes(),
            a.getCreatedAt(),
            a.getUpdatedAt(),
            a.getStartedAt(),
            a.getCompletedAt(),
            a.getCancelledAt(),
            a.getCancellationReason()
        );
    }

    private String generateTempRef() {
        return "TMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
