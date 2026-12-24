package com.lovedeep.scheduler.worker.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.lovedeep.scheduler.common.domain.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SleepJobHandler implements JobHandler {

    private static final Logger log = LoggerFactory.getLogger(SleepJobHandler.class);

    @Override
    public String type() {
        return "SLEEP";
    }

    @Override
    public void handle(Job job, JsonNode payload) {
        long millis = Math.max(0L, payload.path("millis").asLong(1000L));
        log.info("Job {} [SLEEP] sleeping for {} ms (attempt {}/{})",
                job.getId(), millis, job.getAttempts(), job.getMaxAttempts());
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new JobExecutionException("Worker interrupted while sleeping", ex, true);
        }
    }
}

