package com.lovedeep.scheduler.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateScheduleRequest(
        @NotBlank(message = "jobType is required")
        String jobType,

        @NotNull(message = "payload is required")
        JsonNode payload,

        @NotBlank(message = "cronExpr is required (6-field Spring cron)")
        String cronExpr,

        Boolean enabled
) {}
