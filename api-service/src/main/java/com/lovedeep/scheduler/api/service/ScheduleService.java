package com.lovedeep.scheduler.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lovedeep.scheduler.api.dto.CreateScheduleRequest;
import com.lovedeep.scheduler.api.dto.ScheduleResponse;
import com.lovedeep.scheduler.api.exception.ScheduleNotFoundException;
import com.lovedeep.scheduler.common.domain.Schedule;
import com.lovedeep.scheduler.common.repository.ScheduleRepository;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

@Service
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final ObjectMapper objectMapper;

    public ScheduleService(ScheduleRepository scheduleRepository,
                           ObjectMapper objectMapper) {
        this.scheduleRepository = scheduleRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ScheduleResponse createSchedule(Long ownerId, CreateScheduleRequest request) {
        String cronExpr = request.cronExpr().trim();
        Instant nextFireAt = computeNextFireAt(cronExpr, Instant.now());

        Schedule schedule = new Schedule();
        schedule.setOwnerId(ownerId);
        schedule.setJobType(request.jobType().trim().toUpperCase());
        schedule.setPayload(request.payload().toString());
        schedule.setCronExpr(cronExpr);
        schedule.setEnabled(request.enabled() == null || request.enabled());
        schedule.setNextFireAt(nextFireAt);

        Schedule saved = scheduleRepository.save(schedule);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ScheduleResponse> listSchedules(Long ownerId) {
        return scheduleRepository.findByOwnerIdOrderByIdDesc(ownerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ScheduleResponse getSchedule(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ScheduleNotFoundException(id));
        return toResponse(schedule);
    }

    @Transactional
    public ScheduleResponse toggleSchedule(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ScheduleNotFoundException(id));

        boolean nextState = !schedule.isEnabled();
        schedule.setEnabled(nextState);
        if (nextState) {
            schedule.setNextFireAt(computeNextFireAt(schedule.getCronExpr(), Instant.now()));
        }

        return toResponse(scheduleRepository.save(schedule));
    }

    @Transactional
    public void deleteSchedule(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ScheduleNotFoundException(id));
        scheduleRepository.delete(schedule);
    }

    private Instant computeNextFireAt(String cronExpr, Instant referenceTime) {
        CronExpression expression = CronExpression.parse(cronExpr);
        ZonedDateTime next = expression.next(ZonedDateTime.ofInstant(referenceTime, ZoneOffset.UTC));
        if (next == null) {
            throw new IllegalArgumentException("Cron expression has no future trigger time: " + cronExpr);
        }
        return next.toInstant();
    }

    private ScheduleResponse toResponse(Schedule schedule) {
        return ScheduleResponse.from(schedule, parsePayload(schedule.getPayload()));
    }

    private JsonNode parsePayload(String rawJson) {
        try {
            return objectMapper.readTree(rawJson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored schedule payload is not valid JSON", e);
        }
    }
}

