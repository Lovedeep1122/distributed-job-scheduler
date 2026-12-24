package com.lovedeep.scheduler.common.repository;

import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.common.domain.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {

    Optional<Job> findByOwnerIdAndIdempotencyKey(Long ownerId, String idempotencyKey);

    long countByStatus(JobStatus status);

    Optional<Job> findFirstByStatusOrderByRunAtAsc(JobStatus status);

    @Query(value = """
            SELECT id FROM jobs
            WHERE status = 'PENDING' AND run_at <= NOW(6)
            ORDER BY priority DESC, run_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<Long> lockNextDueJobIds(@Param("limit") int limit);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE jobs
            SET status = 'RUNNING',
                locked_by = :workerId,
                locked_until = DATE_ADD(NOW(6), INTERVAL :leaseSeconds SECOND),
                attempts = attempts + 1,
                updated_at = NOW(6)
            WHERE id IN (:ids)
            """, nativeQuery = true)
    int markClaimed(@Param("ids") List<Long> ids,
                    @Param("workerId") String workerId,
                    @Param("leaseSeconds") int leaseSeconds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE jobs
            SET locked_until = DATE_ADD(NOW(6), INTERVAL :leaseSeconds SECOND),
                updated_at = NOW(6)
            WHERE id = :jobId
              AND locked_by = :workerId
              AND attempts = :attempt
              AND status = 'RUNNING'
            """, nativeQuery = true)
    int extendLease(@Param("jobId") Long jobId,
                    @Param("workerId") String workerId,
                    @Param("attempt") int attempt,
                    @Param("leaseSeconds") int leaseSeconds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE jobs
            SET status = 'SUCCEEDED',
                locked_by = NULL,
                locked_until = NULL,
                updated_at = NOW(6)
            WHERE id = :jobId
              AND locked_by = :workerId
              AND attempts = :attempt
              AND status = 'RUNNING'
            """, nativeQuery = true)
    int completeFenced(@Param("jobId") Long jobId,
                       @Param("workerId") String workerId,
                       @Param("attempt") int attempt);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE jobs
            SET status = :nextStatus,
                run_at = DATE_ADD(NOW(6), INTERVAL :delayMicros MICROSECOND),
                locked_by = NULL,
                locked_until = NULL,
                last_error = :lastError,
                updated_at = NOW(6)
            WHERE id = :jobId
              AND locked_by = :workerId
              AND attempts = :attempt
              AND status = 'RUNNING'
            """, nativeQuery = true)
    int failFenced(@Param("jobId") Long jobId,
                   @Param("workerId") String workerId,
                   @Param("attempt") int attempt,
                   @Param("nextStatus") String nextStatus,
                   @Param("delayMicros") long delayMicros,
                   @Param("lastError") String lastError);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE jobs
            SET status = CASE WHEN attempts >= max_attempts THEN 'DEAD' ELSE 'PENDING' END,
                locked_by = NULL,
                locked_until = NULL,
                last_error = 'Lease expired before worker completed execution',
                updated_at = NOW(6)
            WHERE status = 'RUNNING'
              AND locked_until < NOW(6)
            """, nativeQuery = true)
    int recoverExpiredLeases();
}