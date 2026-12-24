package com.lovedeep.scheduler.worker.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.common.retry.RetryDecision;
import com.lovedeep.scheduler.worker.config.WorkerProperties;
import com.lovedeep.scheduler.worker.handler.JobExecutionException;
import com.lovedeep.scheduler.worker.handler.JobHandler;
import com.lovedeep.scheduler.worker.handler.JobHandlerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ScheduledFuture;

@Component
public class JobExecutor {

    private static final Logger log = LoggerFactory.getLogger(JobExecutor.class);

    private final JobHandlerRegistry handlerRegistry;
    private final JobLifecycleService lifecycleService;
    private final LeaseHeartbeatManager heartbeatManager;
    private final ObjectMapper objectMapper;
    private final WorkerProperties props;

    public JobExecutor(JobHandlerRegistry handlerRegistry,
                       JobLifecycleService lifecycleService,
                       LeaseHeartbeatManager heartbeatManager,
                       ObjectMapper objectMapper,
                       WorkerProperties props) {
        this.handlerRegistry = handlerRegistry;
        this.lifecycleService = lifecycleService;
        this.heartbeatManager = heartbeatManager;
        this.objectMapper = objectMapper;
        this.props = props;
    }

    public void execute(Job job) {
        Instant startedAt = Instant.now();
        String workerId = props.id();

        ScheduledFuture<?> heartbeat = heartbeatManager.start(
                job.getId(),
                workerId,
                job.getAttempts(),
                props.leaseSeconds(),
                props.heartbeatIntervalMs()
        );

        try {
            JobHandler handler = handlerRegistry.getRequired(job.getType());
            JsonNode payload = objectMapper.readTree(job.getPayload());
            handler.handle(job, payload);

            boolean updated = lifecycleService.markSucceeded(job, workerId, startedAt);
            if (updated) {
                log.info("Job {} SUCCEEDED on attempt {} by {}", job.getId(), job.getAttempts(), workerId);
            }
        } catch (Exception ex) {
            boolean retryable = !(ex instanceof JobExecutionException jee) || jee.isRetryable();
            RetryDecision decision = RetryDecision.evaluate(job.getAttempts(), job.getMaxAttempts(), retryable);
            String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();

            boolean updated = lifecycleService.markFailed(job, workerId, startedAt, decision, message);
            if (updated) {
                log.warn("Job {} FAILED on attempt {}/{} -> nextStatus={}, delayMs={}, error={}",
                        job.getId(), job.getAttempts(), job.getMaxAttempts(),
                        decision.nextStatus(), decision.delay().toMillis(), message);
            }
        } finally {
            heartbeat.cancel(false);
        }
    }
}
