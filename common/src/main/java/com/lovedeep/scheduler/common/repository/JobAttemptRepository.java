package com.lovedeep.scheduler.common.repository;

import com.lovedeep.scheduler.common.domain.JobAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobAttemptRepository extends JpaRepository<JobAttempt, Long> {
    List<JobAttempt> findByJobIdOrderByAttemptNoAsc(Long jobId);
}
