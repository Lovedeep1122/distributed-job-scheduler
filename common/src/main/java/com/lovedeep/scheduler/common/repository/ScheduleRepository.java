package com.lovedeep.scheduler.common.repository;

import com.lovedeep.scheduler.common.domain.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findByEnabledTrueAndNextFireAtLessThanEqual(Instant now);
    List<Schedule> findByOwnerIdOrderByIdDesc(Long ownerId);

}

