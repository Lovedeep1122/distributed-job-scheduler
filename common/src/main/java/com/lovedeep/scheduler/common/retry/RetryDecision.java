package com.lovedeep.scheduler.common.retry;

import com.lovedeep.scheduler.common.domain.JobStatus;
import java.time.Duration;

public record RetryDecision(JobStatus nextStatus, Duration delay) {

    public static RetryDecision evaluate(int attempts, int maxAttempts, boolean retryable) {
        if (!retryable || attempts >= maxAttempts) {
            return new RetryDecision(JobStatus.DEAD, Duration.ZERO);
        }
        return new RetryDecision(JobStatus.PENDING, BackoffPolicy.nextDelay(attempts));
    }

    public boolean isDead() {
        return nextStatus == JobStatus.DEAD;
    }
}