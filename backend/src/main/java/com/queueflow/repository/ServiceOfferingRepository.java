package com.queueflow.repository;

import com.queueflow.entity.ServiceOffering;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, Long> {
    List<ServiceOffering> findByActiveTrueOrderByCategoryAscNameAsc();
    List<ServiceOffering> findAllByOrderByCategoryAscNameAsc();
    Optional<ServiceOffering> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
    List<ServiceOffering> findByAssignedStaffId(Long staffId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ServiceOffering s WHERE s.id = :id")
    Optional<ServiceOffering> findByIdForUpdate(@Param("id") Long id);
}
