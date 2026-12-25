package com.queueflow.service;

import com.queueflow.entity.*;
import com.queueflow.exception.BadRequestException;
import com.queueflow.repository.AppointmentRepository;
import com.queueflow.repository.QueueCounterRepository;
import com.queueflow.repository.QueueEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QueueServiceTest {

    @Mock private QueueCounterRepository counters;
    @Mock private QueueEntryRepository entries;
    @Mock private AppointmentRepository appointments;
    @Mock private NotificationService notifications;
    @Mock private CacheService cache;
    @Mock private SimpMessagingTemplate messaging;

    private QueueService queueService;

    @BeforeEach
    void setUp() {
        queueService = new QueueService(counters, entries, appointments, notifications, cache, messaging, 2);
    }

    @Test
    void allocateNextQueueNumberIncrementsPessimisticCounter() {
        LocalDate date = LocalDate.now().plusDays(1);
        QueueCounter qc = new QueueCounter();
        qc.setAppointmentDate(date);
        qc.setServiceKey("GLOBAL");
        qc.setLastNumber(7);
        when(counters.findForUpdate(date, "GLOBAL")).thenReturn(Optional.of(qc));
        when(counters.save(any(QueueCounter.class))).thenAnswer(inv -> inv.getArgument(0));

        int next = queueService.allocateNextQueueNumber(date);

        assertEquals(8, next);
        assertEquals(8, qc.getLastNumber());
    }

    @Test
    void transitionWaitingToServingSendsTurnNotification() {
        LocalDate date = LocalDate.now();
        Appointment appt = new Appointment();
        appt.setId(1L);
        appt.setEmail("a@example.com");
        appt.setServiceName("Customer Support");
        appt.setAppointmentDate(date);
        appt.setQueueNumber(1);
        appt.setStatus(AppointmentStatus.WAITING);

        QueueEntry entry = new QueueEntry();
        entry.setId(10L);
        entry.setAppointment(appt);
        entry.setServiceName("Customer Support");
        entry.setQueueDate(date);
        entry.setQueueNumber(1);
        entry.setStatus(QueueStatus.WAITING);

        when(appointments.findById(1L)).thenReturn(Optional.of(appt));
        when(entries.findByAppointmentId(1L)).thenReturn(Optional.of(entry));
        when(entries.findBoardEntriesForDate(date)).thenReturn(List.of(entry));
        when(entries.findDetailedByAppointmentId(1L)).thenReturn(Optional.of(entry));

        var res = queueService.transitionStatus(1L, QueueStatus.SERVING, null);

        assertEquals("SERVING", res.status());
        assertEquals(AppointmentStatus.SERVING, appt.getStatus());
        verify(notifications).notify(isNull(), eq("a@example.com"), eq(appt), eq(NotificationType.QUEUE_SERVING_NOW), any(), any());
    }

    @Test
    void rejectsInvalidTransitionFromCompletedToWaiting() {
        Appointment appt = new Appointment();
        appt.setId(2L);
        appt.setStatus(AppointmentStatus.COMPLETED);
        QueueEntry entry = new QueueEntry();
        entry.setAppointment(appt);
        entry.setStatus(QueueStatus.COMPLETED);

        when(appointments.findById(2L)).thenReturn(Optional.of(appt));
        when(entries.findByAppointmentId(2L)).thenReturn(Optional.of(entry));

        assertThrows(BadRequestException.class, () ->
            queueService.transitionStatus(2L, QueueStatus.WAITING, null)
        );
    }
}
