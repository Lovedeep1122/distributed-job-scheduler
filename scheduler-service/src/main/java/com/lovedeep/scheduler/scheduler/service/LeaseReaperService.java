package com.lovedeep.scheduler.scheduler.service;

import com.lovedeep.scheduler.common.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaseReaperService {

    private static final Logger log = LoggerFactory.getLogger(LeaseReaperService.class);

    private final JobRepository jobRepository;

    public LeaseReaperService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional
    public int reapExpiredLeases() {
        int recovered = jobRepository.recoverExpiredLeases();
        if (recovered > 0) {
            log.warn("Reaped {} expired job lease(s) and returned them to PENDING/DEAD", recovered);
        }
        return recovered;
    }
}
