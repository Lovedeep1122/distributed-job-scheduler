package com.lovedeep.scheduler.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.common.domain.JobStatus;

import java.time.Instant;
import java.util.List;

public record JobResponse(
        Long id,
        String type,
        JsonNode payload,
        JobStatus status,
        int priority,
        Instant runAt,
        int attempts,
        int maxAttempts,
        String idempotencyKey,
        String lockedBy,
        Instant lockedUntil,
        String lastError,
        Instant createdAt,
        Instant updatedAt,
        List<JobAttemptResponse> attemptHistory
) {
    public static JobResponse from(Job job, JsonNode parsedPayload, List<JobAttemptResponse> history) {
        return new JobResponse(
                job.getId(),
                job.getType(),
                parsedPayload,
                job.getStatus(),
                job.getPriority(),
                job.getRunAt(),
                job.getAttempts(),
                job.getMaxAttempts(),
                job.getIdempotencyKey(),
                job.getLockedBy(),
                job.getLockedUntil(),
                job.getLastError(),
                job.getCreatedAt(),
                job.getUpdatedAt(),
                history
        );
    }
}
