package com.lovedeep.scheduler.worker.engine;

import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.worker.config.WorkerProperties;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Component
public class WorkerPoller {

    private static final Logger log = LoggerFactory.getLogger(WorkerPoller.class);

    private final JobClaimer jobClaimer;
    private final JobExecutor jobExecutor;
    private final WorkerProperties props;
    private final ExecutorService workerPool;
    private final Semaphore permits;

    public WorkerPoller(JobClaimer jobClaimer,
                        JobExecutor jobExecutor,
                        WorkerProperties props) {
        this.jobClaimer = jobClaimer;
        this.jobExecutor = jobExecutor;
        this.props = props;
        this.workerPool = Executors.newFixedThreadPool(props.concurrency());
        this.permits = new Semaphore(props.concurrency());
    }

    @Scheduled(fixedDelayString = "${worker.poll-interval-ms:1000}")
    public void poll() {
        int available = permits.availablePermits();
        if (available <= 0) {
            return;
        }

        int toClaim = Math.min(props.batchSize(), available);
        if (!permits.tryAcquire(toClaim)) {
            return;
        }

        List<Job> claimed;
        try {
            claimed = jobClaimer.claimBatch(props.id(), toClaim, props.leaseSeconds());
        } catch (RuntimeException ex) {
            permits.release(toClaim);
            log.error("Error claiming jobs from database", ex);
            return;
        }

        int unused = toClaim - claimed.size();
        if (unused > 0) {
            permits.release(unused);
        }

        for (Job job : claimed) {
            try {
                workerPool.submit(() -> {
                    try {
                        jobExecutor.execute(job);
                    } finally {
                        permits.release();
                    }
                });
            } catch (RuntimeException ex) {
                permits.release();
                log.warn("Rejected job {} because worker pool is shutting down", job.getId());
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down worker pool for {}...", props.id());
        workerPool.shutdown();
        try {
            if (!workerPool.awaitTermination(30, TimeUnit.SECONDS)) {
                workerPool.shutdownNow();
            }
        } catch (InterruptedException ex) {
            workerPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
