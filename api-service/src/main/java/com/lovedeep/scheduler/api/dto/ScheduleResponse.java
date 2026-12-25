package com.lovedeep.scheduler.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.lovedeep.scheduler.common.domain.Schedule;

import java.time.Instant;

public record ScheduleResponse(
        Long id,
        String jobType,
        JsonNode payload,
        String cronExpr,
        boolean enabled,
        Instant nextFireAt
) {
    public static ScheduleResponse from(Schedule schedule, JsonNode parsedPayload) {
        return new ScheduleResponse(
                schedule.getId(),
                schedule.getJobType(),
                parsedPayload,
                schedule.getCronExpr(),
                schedule.isEnabled(),
                schedule.getNextFireAt()
        );
    }
}
