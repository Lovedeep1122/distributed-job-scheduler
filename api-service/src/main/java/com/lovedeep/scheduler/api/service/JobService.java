package com.lovedeep.scheduler.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lovedeep.scheduler.api.dto.JobAttemptResponse;
import com.lovedeep.scheduler.api.dto.JobResponse;
import com.lovedeep.scheduler.api.dto.QueueStatsResponse;
import com.lovedeep.scheduler.api.dto.SubmitJobRequest;
import com.lovedeep.scheduler.api.exception.JobNotFoundException;
import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.common.domain.JobStatus;
import com.lovedeep.scheduler.common.repository.JobAttemptRepository;
import com.lovedeep.scheduler.common.repository.JobRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final JobAttemptRepository jobAttemptRepository;
    private final ObjectMapper objectMapper;

    public JobService(JobRepository jobRepository,
                      JobAttemptRepository jobAttemptRepository,
                      ObjectMapper objectMapper) {
        this.jobRepository = jobRepository;
        this.jobAttemptRepository = jobAttemptRepository;
        this.objectMapper = objectMapper;
    }

    public JobResponse submitJob(Long ownerId, String idempotencyKey, SubmitJobRequest request) {
        Optional<Job> existing = jobRepository.findByOwnerIdAndIdempotencyKey(ownerId, idempotencyKey);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Job job = new Job();
        job.setOwnerId(ownerId);
        job.setType(request.type().trim());
        job.setPayload(request.payload().toString());
        job.setStatus(JobStatus.PENDING);
        job.setPriority(request.priority() != null ? request.priority() : 0);
        job.setMaxAttempts(request.maxAttempts() != null ? request.maxAttempts() : 3);
        job.setRunAt(request.runAt() != null ? request.runAt() : Instant.now());
        job.setIdempotencyKey(idempotencyKey.trim());

        try {
            Job saved = jobRepository.saveAndFlush(job);
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            Job duplicate = jobRepository.findByOwnerIdAndIdempotencyKey(ownerId, idempotencyKey)
                    .orElseThrow(() -> ex);
            return toResponse(duplicate);
        }
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
        return toResponse(job);
    }

    @Transactional
    public JobResponse cancelJob(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
        if (job.getStatus() != JobStatus.PENDING) {
            throw new IllegalStateException("Only PENDING jobs can be cancelled; current status is " + job.getStatus());
        }
        job.setStatus(JobStatus.CANCELLED);
        return toResponse(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public QueueStatsResponse getQueueStats() {
        Map<JobStatus, Long> counts = new EnumMap<>(JobStatus.class);
        for (JobStatus status : JobStatus.values()) {
            counts.put(status, jobRepository.countByStatus(status));
        }

        long oldestPendingAgeSeconds = jobRepository
                .findFirstByStatusOrderByRunAtAsc(JobStatus.PENDING)
                .map(job -> Math.max(0L, Duration.between(job.getRunAt(), Instant.now()).getSeconds()))
                .orElse(0L);

        return new QueueStatsResponse(counts, oldestPendingAgeSeconds);
    }

    private JobResponse toResponse(Job job) {
        List<JobAttemptResponse> history = jobAttemptRepository
                .findByJobIdOrderByAttemptNoAsc(job.getId())
                .stream()
                .map(JobAttemptResponse::from)
                .toList();
        return JobResponse.from(job, parsePayload(job.getPayload()), history);
    }

    private JsonNode parsePayload(String rawJson) {
        try {
            return objectMapper.readTree(rawJson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored job payload is not valid JSON", e);
        }
    }
}
