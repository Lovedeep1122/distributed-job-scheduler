package com.lovedeep.scheduler.worker.engine;

import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.common.domain.JobAttempt;
import com.lovedeep.scheduler.common.repository.JobAttemptRepository;
import com.lovedeep.scheduler.common.repository.JobRepository;
import com.lovedeep.scheduler.common.retry.RetryDecision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class JobLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(JobLifecycleService.class);
    private static final int MAX_ERROR_LENGTH = 1000;

    private final JobRepository jobRepository;
    private final JobAttemptRepository jobAttemptRepository;

    public JobLifecycleService(JobRepository jobRepository,
                               JobAttemptRepository jobAttemptRepository) {
        this.jobRepository = jobRepository;
        this.jobAttemptRepository = jobAttemptRepository;
    }

    @Transactional
    public boolean extendLease(Long jobId, String workerId, int attempt, int leaseSeconds) {
        int updated = jobRepository.extendLease(jobId, workerId, attempt, leaseSeconds);
        return updated == 1;
    }

    @Transactional
    public boolean markSucceeded(Job job, String workerId, Instant startedAt) {
        int updated = jobRepository.completeFenced(job.getId(), workerId, job.getAttempts());
        if (updated == 0) {
            log.warn("Fencing rejected completion for job {} (worker={}, attempt={}) — lease was lost",
                    job.getId(), workerId, job.getAttempts());
            return false;
        }
        saveAttempt(job, workerId, startedAt, "SUCCEEDED", null);
        return true;
    }

    @Transactional
    public boolean markFailed(Job job, String workerId, Instant startedAt,
                              RetryDecision decision, String rawError) {
        String error = truncate(rawError);
        long delayMicros = decision.delay().toMillis() * 1000L;

        int updated = jobRepository.failFenced(
                job.getId(),
                workerId,
                job.getAttempts(),
                decision.nextStatus().name(),
                delayMicros,
                error
        );
        if (updated == 0) {
            log.warn("Fencing rejected failure update for job {} (worker={}, attempt={}) — lease was lost",
                    job.getId(), workerId, job.getAttempts());
            return false;
        }
        saveAttempt(job, workerId, startedAt, "FAILED", error);
        return true;
    }

    private void saveAttempt(Job job, String workerId, Instant startedAt, String outcome, String error) {
        JobAttempt attempt = new JobAttempt();
        attempt.setJobId(job.getId());
        attempt.setAttemptNo(job.getAttempts());
        attempt.setWorkerId(workerId);
        attempt.setStartedAt(startedAt);
        attempt.setFinishedAt(Instant.now());
        attempt.setOutcome(outcome);
        attempt.setError(error);
        jobAttemptRepository.save(attempt);
    }

    private String truncate(String text) {
        if (text == null || text.length() <= MAX_ERROR_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_ERROR_LENGTH);
    }
}
