package com.queueflow.repository;

import com.queueflow.entity.Appointment;
import com.queueflow.entity.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    List<Appointment> findByAppointmentDateOrderByQueueNumberAsc(LocalDate date);

    List<Appointment> findByAppointmentDateAndStatusOrderByQueueNumberAsc(LocalDate date, AppointmentStatus status);

    List<Appointment> findByUserIdOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc(Long userId);

    List<Appointment> findByEmailIgnoreCaseOrderByAppointmentDateDescAppointmentTimeDescCreatedAtDesc(String email);

    List<Appointment> findByStaffIdAndAppointmentDateOrderByQueueNumberAsc(Long staffId, LocalDate date);

    Optional<Appointment> findByReferenceCode(String referenceCode);

    long countByAppointmentDate(LocalDate date);

    long countByAppointmentDateAndStatus(LocalDate date, AppointmentStatus status);

    long countByStatus(AppointmentStatus status);

    @Query("""
        SELECT COUNT(a) FROM Appointment a
        WHERE a.service.id = :serviceId
          AND a.appointmentDate = :date
          AND a.appointmentTime = :time
          AND a.status NOT IN :excluded
    """)
    long countActiveBookingsForSlot(
        @Param("serviceId") Long serviceId,
        @Param("date") LocalDate date,
        @Param("time") LocalTime time,
        @Param("excluded") Collection<AppointmentStatus> excluded
    );

    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE LOWER(a.email) = LOWER(:email)
          AND a.service.id = :serviceId
          AND a.appointmentDate = :date
          AND a.appointmentTime = :time
          AND a.status NOT IN :excluded
    """)
    boolean existsDuplicateBooking(
        @Param("email") String email,
        @Param("serviceId") Long serviceId,
        @Param("date") LocalDate date,
        @Param("time") LocalTime time,
        @Param("excluded") Collection<AppointmentStatus> excluded
    );

    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE LOWER(a.email) = LOWER(:email)
          AND a.service.id = :serviceId
          AND a.appointmentDate = :date
          AND a.appointmentTime = :time
          AND a.status NOT IN :excluded
          AND a.id <> :excludeId
    """)
    boolean existsDuplicateBookingExcluding(
        @Param("email") String email,
        @Param("serviceId") Long serviceId,
        @Param("date") LocalDate date,
        @Param("time") LocalTime time,
        @Param("excluded") Collection<AppointmentStatus> excluded,
        @Param("excludeId") Long excludeId
    );

    @Query("""
        SELECT a FROM Appointment a
        WHERE (a.user.id = :userId OR LOWER(a.email) = LOWER(:email))
        ORDER BY a.appointmentDate DESC, a.appointmentTime DESC, a.createdAt DESC
    """)
    Page<Appointment> findCustomerAppointmentsAll(
        @Param("userId") Long userId,
        @Param("email") String email,
        Pageable pageable
    );

    @Query("""
        SELECT a FROM Appointment a
        WHERE (a.user.id = :userId OR LOWER(a.email) = LOWER(:email))
          AND a.status = :status
        ORDER BY a.appointmentDate DESC, a.appointmentTime DESC, a.createdAt DESC
    """)
    Page<Appointment> findCustomerAppointmentsByStatus(
        @Param("userId") Long userId,
        @Param("email") String email,
        @Param("status") AppointmentStatus status,
        Pageable pageable
    );

    List<Appointment> findByAppointmentDateBetweenOrderByAppointmentDateAsc(LocalDate start, LocalDate end);

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.appointmentDate = :date
          AND a.status = 'WAITING'
          AND a.appointmentTime IS NOT NULL
    """)
    List<Appointment> findWaitingWithTimeForDate(@Param("date") LocalDate date);
}
