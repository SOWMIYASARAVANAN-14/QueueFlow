package com.queueflow.repository;

import com.queueflow.entity.Availability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByServiceIdOrderByDayOfWeekAscStartTimeAsc(Long serviceId);
    List<Availability> findByServiceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(Long serviceId, DayOfWeek dayOfWeek);
    List<Availability> findByServiceIdAndActiveTrue(Long serviceId);
    void deleteByServiceId(Long serviceId);
}
