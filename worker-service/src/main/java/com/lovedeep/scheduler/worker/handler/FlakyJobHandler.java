package com.lovedeep.scheduler.worker.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.lovedeep.scheduler.common.domain.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class FlakyJobHandler implements JobHandler {

    private static final Logger log = LoggerFactory.getLogger(FlakyJobHandler.class);

    @Override
    public String type() {
        return "FLAKY";
    }

    @Override
    public void handle(Job job, JsonNode payload) {
        int failUntilAttempt = payload.path("failUntilAttempt").asInt(2);
        boolean retryable = payload.path("retryable").asBoolean(true);

        if (job.getAttempts() <= failUntilAttempt) {
            throw new JobExecutionException(
                    "Simulated failure on attempt " + job.getAttempts() + " of " + job.getMaxAttempts(),
                    retryable
            );
        }

        log.info("Job {} [FLAKY] succeeded on attempt {}", job.getId(), job.getAttempts());
    }
}
