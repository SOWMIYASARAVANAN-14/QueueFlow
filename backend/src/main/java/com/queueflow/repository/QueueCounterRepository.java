package com.queueflow.repository;

import com.queueflow.entity.QueueCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface QueueCounterRepository extends JpaRepository<QueueCounter, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT qc FROM QueueCounter qc WHERE qc.appointmentDate = :date AND qc.serviceKey = :serviceKey")
    Optional<QueueCounter> findForUpdate(@Param("date") LocalDate date, @Param("serviceKey") String serviceKey);
}
