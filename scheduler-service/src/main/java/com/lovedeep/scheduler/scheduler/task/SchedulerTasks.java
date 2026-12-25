package com.lovedeep.scheduler.scheduler.task;

import com.lovedeep.scheduler.scheduler.service.CronDispatchService;
import com.lovedeep.scheduler.scheduler.service.LeaseReaperService;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SchedulerTasks {

    private final LeaseReaperService leaseReaperService;
    private final CronDispatchService cronDispatchService;

    public SchedulerTasks(LeaseReaperService leaseReaperService,
                          CronDispatchService cronDispatchService) {
        this.leaseReaperService = leaseReaperService;
        this.cronDispatchService = cronDispatchService;
    }

    @Scheduled(fixedDelayString = "${scheduler.reaper-interval-ms:5000}")
    @SchedulerLock(name = "expiredLeaseReaper", lockAtMostFor = "PT30S", lockAtLeastFor = "PT2S")
    public void runLeaseReaper() {
        LockAssert.assertLocked();
        leaseReaperService.reapExpiredLeases();
    }

    @Scheduled(fixedDelayString = "${scheduler.cron-poll-interval-ms:5000}")
    @SchedulerLock(name = "cronScheduleDispatcher", lockAtMostFor = "PT30S", lockAtLeastFor = "PT2S")
    public void runCronDispatcher() {
        LockAssert.assertLocked();
        cronDispatchService.dispatchDueSchedules();
    }
}
