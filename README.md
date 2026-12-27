# Distributed Job Scheduler

[![CI](https://github.com/Lovedeep1122/distributed-job-scheduler/actions/workflows/ci.yml/badge.svg)](https://github.com/Lovedeep1122/distributed-job-scheduler/actions/workflows/ci.yml)

A multi-module **Java 21 + Spring Boot + MySQL** distributed job scheduler designed around safe concurrent claiming, fenced lease ownership, cron dispatching, retries with backoff, dead-letter transitions, and stateless JWT security.

---

## Architecture

```mermaid
flowchart LR
    Client[Client / Swagger UI] -->|JWT bearerAuth| API[api-service]
    API -->|Create Jobs & Schedules| DB[(MySQL - port 3307)]
    Scheduler[scheduler-service<br/>ShedLock + Cron + Reaper] -->|Dispatch Due Schedules<br/>& Reclaim Expired Leases| DB
    Worker[worker-service<br/>Poller + Heartbeat + Executor] -->|FOR UPDATE SKIP LOCKED<br/>& Fenced Lease Updates| DB
```

### Maven Modules (`com.lovedeep.scheduler:0.1.0-SNAPSHOT`)

| Module | Responsibility |
|---|---|
| **`common`** | Shared JPA entities (`Job`, `JobAttempt`, `Schedule`, `JobStatus`), Spring Data repositories (`JobRepository`, `ScheduleRepository`, `JobAttemptRepository`), native SQL claiming/fencing queries, and `RetryDecision` evaluation. |
| **`api-service`** | Client-facing REST API with JWT authentication, role-based access control (`ROLE_CLIENT`), ownership checks against cross-user access, and OpenAPI/Swagger UI (`bearerAuth`). |
| **`scheduler-service`** | Coordinates periodic background tasks using **ShedLock**: dispatches due 6-field UTC cron schedules (`CronDispatchService`) and reclaims abandoned `RUNNING` leases (`LeaseReaperService`). |
| **`worker-service`** | Polls pending jobs (`WorkerPoller`, `JobClaimer`), extends leases via background heartbeats (`LeaseHeartbeatManager`), executes handlers (`JobExecutor`, `JobHandlerRegistry`), and records fenced outcomes plus execution attempts (`JobLifecycleService`). |

---

## Core Reliability & Security Design

### 1. Lock-Safe Job Claiming (`FOR UPDATE SKIP LOCKED`)
Workers select due jobs inside `JobRepository.lockNextDueJobIds` without blocking competing worker instances on already-locked rows:

```sql
SELECT id FROM jobs
WHERE status = 'PENDING' AND run_at <= NOW(6)
ORDER BY priority DESC, run_at ASC
LIMIT :limit
FOR UPDATE SKIP LOCKED
```

`markClaimed` then transitions claimed rows to `RUNNING`, sets `locked_by` and `locked_until` using `INTERVAL :leaseSeconds SECOND`, and increments `attempts`.

### 2. Fenced Lease Updates & Heartbeats
Long-running jobs renew their lease through `LeaseHeartbeatManager`, and the worker cancels the heartbeat in a `finally` block once execution ends. Every lease mutation (`extendLease`, `completeFenced`, `failFenced`) is fenced by:

```sql
WHERE id = :jobId
  AND locked_by = :workerId
  AND attempts = :attempt
  AND status = 'RUNNING'
```

If a lease expires and another worker reclaims the job, the stale worker's update matches `0` rows—`JobLifecycleService` logs a warning and skips saving a duplicate `JobAttempt`.

### 3. Retries, Backoff & Dead-Letter State
- `JobExecutor` parses the JSON payload with Jackson `ObjectMapper` and resolves the handler via `JobHandlerRegistry` (case-insensitive immutable map lookup; missing types throw a non-retryable `JobExecutionException`).
- Failures evaluate `RetryDecision.evaluate(attempts, maxAttempts, retryable)` and convert the backoff delay to microseconds (`delay.toMillis() * 1000L`) for `failFenced`.
- Retryable errors with remaining attempts move back to `PENDING` at the delayed `run_at`; non-retryable errors or exhausted attempts move to `DEAD`.
- Recorded error messages are capped at `1000` characters (`MAX_ERROR_LENGTH`), falling back to the exception's simple class name when `getMessage()` is `null`.

### 4. Expired Lease Recovery
`LeaseReaperService.reapExpiredLeases()` runs a single atomic `UPDATE` via `JobRepository.recoverExpiredLeases()` (coordinated with ShedLock in `scheduler-service`):

```sql
UPDATE jobs
SET status = CASE WHEN attempts >= max_attempts THEN 'DEAD' ELSE 'PENDING' END,
    locked_by = NULL,
    locked_until = NULL,
    last_error = 'Lease expired before worker completed execution',
    updated_at = NOW(6)
WHERE status = 'RUNNING'
  AND locked_until < NOW(6)
```

### 5. Idempotent UTC Cron Dispatch
`CronDispatchService` polls enabled due schedules (`findByEnabledTrueAndNextFireAtLessThanEqual`), builds a deterministic idempotency key per slot:

```text
schedule-{scheduleId}-{fireSlotEpochMilli}
```

It checks `findByOwnerIdAndIdempotencyKey`, persists via `saveAndFlush` (catching `DataIntegrityViolationException` if a concurrent trigger races on the unique key), and computes the next trigger time using Spring's `CronExpression` in `ZoneOffset.UTC` with default `priority = 0` and `maxAttempts = 3`.

### 6. Security & API Docs
- Stateless JWT authentication with `ROLE_CLIENT` role-based access control.
- Resource ownership enforcement to block cross-user modifications (e.g., toggling another user's schedule throws an access-denied error without saving).
- Swagger UI configured with `bearerAuth` for authenticated endpoint testing (`/swagger-ui/index.html`).

---

## Tech Stack

- **Language & Framework:** Java 21, Spring Boot, Maven (4-module reactor)
- **Database & Coordination:** MySQL (port `3307`), Spring Data JPA, ShedLock, Docker
- **Security & Docs:** JWT, Spring Security, Swagger / OpenAPI (`bearerAuth`)
- **Built-in Handlers:** `SleepJobHandler`, `FlakyJobHandler`
- **Testing & CI:** JUnit 5, Mockito, AssertJ, GitHub Actions

---

## Project Structure

```text
distributed-job-scheduler/
├── .github/workflows/ci.yml
├── common/
│   └── src/main/java/com/lovedeep/scheduler/common/
│       ├── domain/          # Job, JobAttempt, Schedule, JobStatus
│       ├── repository/      # JobRepository, ScheduleRepository, JobAttemptRepository
│       └── retry/           # RetryDecision
├── api-service/             # REST API, JWT auth, RBAC, Swagger UI + 12 unit tests
├── scheduler-service/       # ShedLockConfig, CronDispatchService, LeaseReaperService, SchedulerTasks + 6 unit tests
├── worker-service/          # WorkerPoller, JobClaimer, JobExecutor, JobLifecycleService, LeaseHeartbeatManager, Handlers + 17 unit tests
└── pom.xml
```

---

## Local Development

### Prerequisites
- **Java 21**
- **Maven**
- **Docker** (for running MySQL on port `3307`)

### 1. Clone the repository
```bash
git clone [https://github.com/Lovedeep1122/distributed-job-scheduler.git](https://github.com/Lovedeep1122/distributed-job-scheduler.git)
cd distributed-job-scheduler
```

### 2. Start MySQL
Start your MySQL container mapped to host port `3307` and ensure your database credentials match each service's configuration (`application.yml` / `application.properties`).

### 3. Install shared `common` module and run services
Because `api-service`, `scheduler-service`, and `worker-service` depend on `com.lovedeep.scheduler:common:0.1.0-SNAPSHOT`, install the reactor modules locally before starting an individual service with `spring-boot:run`:

```bash
mvn clean install -DskipTests
```

Then run each service in its own terminal:

```bash
mvn spring-boot:run -pl api-service
mvn spring-boot:run -pl scheduler-service
mvn spring-boot:run -pl worker-service
```

Once `api-service` is up, open Swagger UI at `/swagger-ui/index.html`, click **Authorize**, and pass your JWT token under **`bearerAuth`**.

---

## Testing & CI

Unit tests use **JUnit 5**, **Mockito** (`@ExtendWith(MockitoExtension.class)`), and **AssertJ**, so they run fast with no Spring context startup or MySQL instance required.

```bash
# Run the full 4-module test suite
mvn clean test

# Run tests for specific modules (with -am so Maven builds common in the reactor)
mvn test -pl api-service -am
mvn test -pl scheduler-service,worker-service -am
```

| Module | Test Classes | Tests |
|---|---|---:|
| **`api-service`** | `AuthServiceTest`, `JobServiceTest`, `ScheduleServiceTest` | 12 |
| **`scheduler-service`** | `CronDispatchServiceTest`, `LeaseReaperServiceTest` | 6 |
| **`worker-service`** | `JobLifecycleServiceTest`, `JobExecutorTest`, `JobHandlerRegistryTest` | 17 |
| **Total** | | **35** |

### GitHub Actions CI
`.github/workflows/ci.yml` runs on every `push` and `pull_request` to `main` using `ubuntu-latest`, least-privilege `contents: read` permissions, `actions/checkout@v7`, `actions/setup-java@v6` (Temurin Java 21 with Maven caching), and:

```bash
mvn --batch-mode clean test
```

---

## Known Limitations & Planned Improvements

- **Cron validation ordering:** In `CronDispatchService.fireSchedule`, `computeNextFireAt` currently runs after `jobRepository.saveAndFlush(job)`. Moving expression parsing ahead of the insert prevents persisting a job row when a schedule holds an invalid cron expression.
- **Schedule linkage metadata:** `Job` defines `schedule_id` and `scheduled_for` columns, which `CronDispatchService` does not yet populate when creating dispatched jobs.
- **Native SQL integration tests:** Unit tests mock `JobRepository`; adding Testcontainers MySQL integration tests would exercise `lockNextDueJobIds`, `extendLease`, `completeFenced`, `failFenced`, and `recoverExpiredLeases` directly against MySQL.


