package com.lovedeep.scheduler.api.controller;

import com.lovedeep.scheduler.api.dto.QueueStatsResponse;
import com.lovedeep.scheduler.api.service.JobService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stats")
public class StatsController {

    private final JobService jobService;

    public StatsController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping("/queue")
    public ResponseEntity<QueueStatsResponse> getQueueStats() {
        return ResponseEntity.ok(jobService.getQueueStats());
    }
}

