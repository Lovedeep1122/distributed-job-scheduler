package com.lovedeep.scheduler.worker.engine;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Component
public class LeaseHeartbeatManager {

    private static final Logger log = LoggerFactory.getLogger(LeaseHeartbeatManager.class);

    private final JobLifecycleService lifecycleService;
    private final ScheduledExecutorService heartbeatPool;

    public LeaseHeartbeatManager(JobLifecycleService lifecycleService) {
        this.lifecycleService = lifecycleService;
        this.heartbeatPool = Executors.newScheduledThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "lease-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
    }

    public ScheduledFuture<?> start(Long jobId, String workerId, int attempt,
                                    int leaseSeconds, long intervalMs) {
        return heartbeatPool.scheduleAtFixedRate(() -> {
            try {
                boolean renewed = lifecycleService.extendLease(jobId, workerId, attempt, leaseSeconds);
                if (renewed) {
                    log.debug("Extended lease for job {} (worker={}, attempt={})", jobId, workerId, attempt);
                } else {
                    log.warn("Lost lease for job {} during heartbeat (worker={}, attempt={})",
                            jobId, workerId, attempt);
                }
            } catch (Exception ex) {
                log.warn("Heartbeat failed for job {} — will retry next tick: {}", jobId, ex.getMessage());
            }
        }, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    public void shutdown() {
        heartbeatPool.shutdownNow();
    }
}
