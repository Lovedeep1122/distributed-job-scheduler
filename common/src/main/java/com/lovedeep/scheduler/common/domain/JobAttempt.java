package com.lovedeep.scheduler.common.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "job_attempts")
public class JobAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_id", nullable = false)
    private Long jobId;

    @Column(name = "attempt_no", nullable = false)
    private int attemptNo;

    @Column(name = "worker_id", nullable = false, length = 128)
    private String workerId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at", nullable = false)
    private Instant finishedAt;

    @Column(nullable = false, length = 32)
    private String outcome;

    @Column(columnDefinition = "text")
    private String error;

    public JobAttempt() {}

    public JobAttempt(Long jobId, int attemptNo, String workerId,
                      Instant startedAt, Instant finishedAt, String outcome, String error) {
        this.jobId = jobId;
        this.attemptNo = attemptNo;
        this.workerId = workerId;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.outcome = outcome;
        this.error = error;
    }

    public Long getId() { return id; }
    public Long getJobId() { return jobId; }
    public int getAttemptNo() { return attemptNo; }
    public String getWorkerId() { return workerId; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public String getOutcome() { return outcome; }
    public String getError() { return error; }
}
