package com.lovedeep.scheduler.api.dto;

import com.lovedeep.scheduler.common.domain.JobStatus;

import java.util.Map;

public record QueueStatsResponse(
        Map<JobStatus, Long> countsByStatus,
        long oldestPendingAgeSeconds
) {}
