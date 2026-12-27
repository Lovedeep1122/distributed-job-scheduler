# Distributed Job Scheduler

[![CI](https://github.com/Lovedeep1122/distributed-job-scheduler/actions/workflows/ci.yml/badge.svg)](https://github.com/Lovedeep1122/distributed-job-scheduler/actions/workflows/ci.yml)

A reliable background-job platform built with Java 21, Spring Boot 3, MySQL 8, Flyway, and Docker.

## Modules
- `common`: Shared JPA entities, retry/backoff policy, and `SKIP LOCKED` / fenced queries
- `api-service`: REST API for job submission, idempotency, schedules, and dead-letter requeue
- `scheduler-service`: Cron schedule scanner and expired-lease reaper guarded by ShedLock
- `worker-service`: Concurrent worker pool, lease heartbeats, and pluggable job handlers

