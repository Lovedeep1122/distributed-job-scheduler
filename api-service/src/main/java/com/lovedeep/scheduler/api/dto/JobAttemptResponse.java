package com.lovedeep.scheduler.api.dto;

import com.lovedeep.scheduler.common.domain.JobAttempt;

import java.time.Instant;

public record JobAttemptResponse(
        Long id,
        int attemptNo,
        String workerId,
        Instant startedAt,
        Instant finishedAt,
        String outcome,
        String error
) {
    public static JobAttemptResponse from(JobAttempt attempt) {
        return new JobAttemptResponse(
                attempt.getId(),
                attempt.getAttemptNo(),
                attempt.getWorkerId(),
                attempt.getStartedAt(),
                attempt.getFinishedAt(),
                attempt.getOutcome(),
                attempt.getError()
        );
    }
}
