package com.lovedeep.scheduler.worker.engine;

import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.common.repository.JobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class JobClaimer {

    private final JobRepository jobRepository;

    public JobClaimer(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional
    public List<Job> claimBatch(String workerId, int batchSize, int leaseSeconds) {
        List<Long> ids = jobRepository.lockNextDueJobIds(batchSize);
        if (ids.isEmpty()) {
            return List.of();
        }
        jobRepository.markClaimed(ids, workerId, leaseSeconds);
        return jobRepository.findAllById(ids);
    }
}
