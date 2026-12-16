# Distributed Job Scheduler
A reliable background-job platform built with Java 21, Spring Boot 3, MySQL 8, Flyway, and Docker.
## Modules
- `common`: Shared JPA entities, retry/backoff policy, and `SKIP LOCKED` / fenced SQL queries
- `api-service`: REST API for job submission, idempotency, schedules, and dead-letter requeue
- `scheduler-service`: Cron schedule scanner and expired-lease reaper guarded by ShedLock
- `worker-service`: Concurrent job claimer, lease heartbeat manager, and pluggable job handlers
