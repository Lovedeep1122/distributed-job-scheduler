package com.lovedeep.scheduler.api.controller;

import com.lovedeep.scheduler.api.dto.CreateScheduleRequest;
import com.lovedeep.scheduler.api.dto.ScheduleResponse;
import com.lovedeep.scheduler.api.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/schedules")
public class ScheduleController {

    private static final Long DEV_OWNER_ID = 1L;

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponse createSchedule(@Valid @RequestBody CreateScheduleRequest request) {
        return scheduleService.createSchedule(DEV_OWNER_ID, request);
    }

    @GetMapping
    public List<ScheduleResponse> listSchedules() {
        return scheduleService.listSchedules(DEV_OWNER_ID);
    }

    @GetMapping("/{id}")
    public ScheduleResponse getSchedule(@PathVariable Long id) {
        return scheduleService.getSchedule(id);
    }

    @PostMapping("/{id}/toggle")
    public ScheduleResponse toggleSchedule(@PathVariable Long id) {
        return scheduleService.toggleSchedule(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSchedule(@PathVariable Long id) {
        scheduleService.deleteSchedule(id);
    }
}
