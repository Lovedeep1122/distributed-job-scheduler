package com.lovedeep.scheduler.worker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "worker")
public record WorkerProperties(
        String id,
        int batchSize,
        int concurrency,
        long pollIntervalMs,
        int leaseSeconds,
        long heartbeatIntervalMs
) {
    public WorkerProperties {
        if (id == null || id.isBlank()) id = "worker-1";
        if (batchSize <= 0) batchSize = 5;
        if (concurrency <= 0) concurrency = 4;
        if (pollIntervalMs <= 0) pollIntervalMs = 1000L;
        if (leaseSeconds <= 0) leaseSeconds = 30;
        if (heartbeatIntervalMs <= 0) heartbeatIntervalMs = 10_000L;
    }
}
