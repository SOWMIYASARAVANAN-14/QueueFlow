package com.queueflow.service;

import com.queueflow.dto.CreateAppointmentRequest;
import com.queueflow.entity.*;
import com.queueflow.exception.BadRequestException;
import com.queueflow.exception.ConflictException;
import com.queueflow.exception.ForbiddenException;
import com.queueflow.repository.AppointmentRepository;
import com.queueflow.repository.QueueEntryRepository;
import com.queueflow.repository.ServiceOfferingRepository;
import com.queueflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock private AppointmentRepository repository;
    @Mock private ServiceOfferingRepository services;
    @Mock private ServiceCatalogService serviceCatalog;
    @Mock private UserRepository users;
    @Mock private QueueEntryRepository queueEntries;
    @Mock private QueueService queueService;
    @Mock private NotificationService notifications;

    private AppointmentService service;
    private User customer;
    private ServiceOffering offering;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(
            repository, services, serviceCatalog, users, queueEntries, queueService, notifications, 30
        );
        customer = new User();
        customer.setId(10L);
        customer.setFullName("Rohan Verma");
        customer.setEmail("rohan@example.com");
        customer.setRole(Role.CUSTOMER);

        offering = new ServiceOffering();
        offering.setId(5L);
        offering.setName("General Consultation");
        offering.setDurationMinutes(20);
        offering.setMaxCapacityPerSlot(2);
        offering.setActive(true);
    }

    @Test
    void rejectsAppointmentInPast() {
        CreateAppointmentRequest req = new CreateAppointmentRequest(
            "Rohan Verma", "rohan@example.com", null, 5L, null,
            LocalDate.now().minusDays(1), LocalTime.of(10, 0), null, null
        );
        assertThrows(BadRequestException.class, () -> service.create(req, customer));
    }

    @Test
    void preventsDuplicateBookingForSameCustomerAndSlot() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime slot = LocalTime.of(10, 30);
        when(services.findByIdForUpdate(5L)).thenReturn(Optional.of(offering));
        when(repository.existsDuplicateBooking(eq("rohan@example.com"), eq(5L), eq(tomorrow), eq(slot), anyCollection()))
            .thenReturn(true);

        CreateAppointmentRequest req = new CreateAppointmentRequest(
            null, null, null, 5L, null, tomorrow, slot, null, null
        );
        assertThrows(ConflictException.class, () -> service.create(req, customer));
    }

    @Test
    void preventsBookingWhenSlotIsAtCapacity() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime slot = LocalTime.of(11, 0);
        when(services.findByIdForUpdate(5L)).thenReturn(Optional.of(offering));
        when(repository.existsDuplicateBooking(anyString(), eq(5L), eq(tomorrow), eq(slot), anyCollection()))
            .thenReturn(false);
        when(serviceCatalog.resolveSlotCapacity(offering, tomorrow, slot)).thenReturn(2);
        when(repository.countActiveBookingsForSlot(eq(5L), eq(tomorrow), eq(slot), anyCollection())).thenReturn(2L);

        CreateAppointmentRequest req = new CreateAppointmentRequest(
            null, null, null, 5L, null, tomorrow, slot, null, null
        );
        assertThrows(ConflictException.class, () -> service.create(req, customer));
    }

    @Test
    void createsAppointmentWithQueueEntryAndConfirmationNotification() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime slot = LocalTime.of(10, 0);
        when(services.findByIdForUpdate(5L)).thenReturn(Optional.of(offering));
        when(repository.existsDuplicateBooking(anyString(), eq(5L), eq(tomorrow), eq(slot), anyCollection()))
            .thenReturn(false);
        when(serviceCatalog.resolveSlotCapacity(offering, tomorrow, slot)).thenReturn(2);
        when(repository.countActiveBookingsForSlot(eq(5L), eq(tomorrow), eq(slot), anyCollection())).thenReturn(0L);
        when(queueService.allocateNextQueueNumber(tomorrow)).thenReturn(3);
        when(repository.saveAndFlush(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId(99L);
            return a;
        });
        when(repository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));
        QueueEntry qe = new QueueEntry();
        qe.setQueuePosition(1);
        qe.setEstimatedWaitMinutes(0);
        when(queueService.createEntryForAppointment(any(Appointment.class))).thenReturn(qe);

        CreateAppointmentRequest req = new CreateAppointmentRequest(
            null, null, null, 5L, null, tomorrow, slot, "First visit", null
        );
        var res = service.create(req, customer);

        assertEquals(3, res.queueNumber());
        assertEquals("WAITING", res.status());
        assertEquals("General Consultation", res.serviceName());
        assertTrue(res.referenceCode().startsWith("QF-"));
        verify(notifications).notify(eq(customer), eq("rohan@example.com"), any(), eq(NotificationType.APPOINTMENT_CONFIRMED), any(), any());
        verify(queueService).broadcastQueueUpdate(eq("APPOINTMENT_CREATED"), eq(tomorrow), eq(5L), eq(99L), eq(3), eq("WAITING"));
    }

    @Test
    void customerCannotAccessAnotherCustomersAppointment() {
        Appointment other = new Appointment();
        other.setId(77L);
        User otherUser = new User();
        otherUser.setId(999L);
        other.setUser(otherUser);
        other.setEmail("other@example.com");
        when(repository.findById(77L)).thenReturn(Optional.of(other));

        assertThrows(ForbiddenException.class, () -> service.getById(77L, customer));
    }
}
