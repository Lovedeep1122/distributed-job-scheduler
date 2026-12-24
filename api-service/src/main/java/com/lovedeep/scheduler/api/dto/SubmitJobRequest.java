package com.lovedeep.scheduler.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record SubmitJobRequest(
        @NotBlank(message = "Job type is required")
        String type,

        @NotNull(message = "Payload is required")
        JsonNode payload,

        Integer priority,

        @Min(value = 1, message = "maxAttempts must be at least 1")
        @Max(value = 20, message = "maxAttempts cannot exceed 20")
        Integer maxAttempts,

        Instant runAt
) {}
