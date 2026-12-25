package com.queueflow.repository;

import com.queueflow.entity.QueueEntry;
import com.queueflow.entity.QueueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface QueueEntryRepository extends JpaRepository<QueueEntry, Long> {

    Optional<QueueEntry> findByAppointmentId(Long appointmentId);

    List<QueueEntry> findByQueueDateOrderByQueueNumberAsc(LocalDate queueDate);

    List<QueueEntry> findByQueueDateAndServiceIdOrderByQueueNumberAsc(LocalDate queueDate, Long serviceId);

    List<QueueEntry> findByQueueDateAndStatusOrderByQueueNumberAsc(LocalDate queueDate, QueueStatus status);

    List<QueueEntry> findByQueueDateAndServiceIdAndStatusOrderByQueueNumberAsc(
        LocalDate queueDate, Long serviceId, QueueStatus status
    );

    long countByQueueDateAndStatus(LocalDate queueDate, QueueStatus status);

    long countByStatus(QueueStatus status);

    @Query("""
        SELECT qe FROM QueueEntry qe
        JOIN FETCH qe.appointment a
        LEFT JOIN FETCH qe.service s
        WHERE qe.queueDate = :date
        ORDER BY qe.queueNumber ASC
    """)
    List<QueueEntry> findBoardEntriesForDate(@Param("date") LocalDate date);

    @Query("""
        SELECT qe FROM QueueEntry qe
        JOIN FETCH qe.appointment a
        LEFT JOIN FETCH qe.service s
        WHERE qe.queueDate = :date
          AND s.id = :serviceId
        ORDER BY qe.queueNumber ASC
    """)
    List<QueueEntry> findBoardEntriesForDateAndService(@Param("date") LocalDate date, @Param("serviceId") Long serviceId);

    @Query("""
        SELECT qe FROM QueueEntry qe
        JOIN FETCH qe.appointment a
        LEFT JOIN FETCH qe.service s
        WHERE qe.appointment.id = :appointmentId
    """)
    Optional<QueueEntry> findDetailedByAppointmentId(@Param("appointmentId") Long appointmentId);

    List<QueueEntry> findByQueueDateAndStartedAtIsNotNull(LocalDate queueDate);

    List<QueueEntry> findByStartedAtIsNotNull();
}
