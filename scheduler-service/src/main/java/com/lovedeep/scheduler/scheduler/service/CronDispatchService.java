package com.lovedeep.scheduler.scheduler.service;

import com.lovedeep.scheduler.common.domain.Job;
import com.lovedeep.scheduler.common.domain.JobStatus;
import com.lovedeep.scheduler.common.domain.Schedule;
import com.lovedeep.scheduler.common.repository.JobRepository;
import com.lovedeep.scheduler.common.repository.ScheduleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

@Service
public class CronDispatchService {

    private static final Logger log = LoggerFactory.getLogger(CronDispatchService.class);
    private static final int DEFAULT_PRIORITY = 0;
    private static final int DEFAULT_MAX_ATTEMPTS = 3;

    private final ScheduleRepository scheduleRepository;
    private final JobRepository jobRepository;

    public CronDispatchService(ScheduleRepository scheduleRepository,
                               JobRepository jobRepository) {
        this.scheduleRepository = scheduleRepository;
        this.jobRepository = jobRepository;
    }

    @Transactional
    public int dispatchDueSchedules() {
        Instant now = Instant.now();
        List<Schedule> dueSchedules = scheduleRepository.findByEnabledTrueAndNextFireAtLessThanEqual(now);
        int dispatchedCount = 0;

        for (Schedule schedule : dueSchedules) {
            try {
                if (fireSchedule(schedule, now)) {
                    dispatchedCount++;
                }
            } catch (IllegalArgumentException ex) {
                log.error("Invalid cron expression '{}' on schedule {}: {}",
                        schedule.getCronExpr(), schedule.getId(), ex.getMessage());
            }
        }

        return dispatchedCount;
    }

    private boolean fireSchedule(Schedule schedule, Instant now) {
        Instant fireSlot = schedule.getNextFireAt();
        String idempotencyKey = "schedule-" + schedule.getId() + "-" + fireSlot.toEpochMilli();

        boolean created = false;
        if (jobRepository.findByOwnerIdAndIdempotencyKey(schedule.getOwnerId(), idempotencyKey).isEmpty()) {
            Job job = new Job();
            job.setOwnerId(schedule.getOwnerId());
            job.setType(schedule.getJobType());
            job.setPayload(schedule.getPayload());
            job.setStatus(JobStatus.PENDING);
            job.setPriority(DEFAULT_PRIORITY);
            job.setMaxAttempts(DEFAULT_MAX_ATTEMPTS);
            job.setRunAt(now);
            job.setIdempotencyKey(idempotencyKey);

            try {
                Job saved = jobRepository.saveAndFlush(job);
                created = true;
                log.info("Dispatched schedule {} -> job {} (key={})",
                        schedule.getId(), saved.getId(), idempotencyKey);
            } catch (DataIntegrityViolationException ex) {
                log.debug("Job already exists for schedule {} slot {} — skipping duplicate",
                        schedule.getId(), fireSlot);
            }
        }

        Instant nextFireAt = computeNextFireAt(schedule.getCronExpr(), now);
        schedule.setNextFireAt(nextFireAt);
        scheduleRepository.save(schedule);
        return created;
    }

    private Instant computeNextFireAt(String cronExpr, Instant referenceTime) {
        CronExpression expression = CronExpression.parse(cronExpr);
        ZonedDateTime next = expression.next(ZonedDateTime.ofInstant(referenceTime, ZoneOffset.UTC));
        if (next == null) {
            throw new IllegalArgumentException("Cron expression has no future trigger time: " + cronExpr);
        }
        return next.toInstant();
    }
}
