CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'ROLE_CLIENT',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

-- Seed a default client user (id = 1) for early testing before JWT auth is wired in
INSERT INTO users (id, username, password_hash, role)
VALUES (1, 'dev-client', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'ROLE_CLIENT');

CREATE TABLE schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    cron_expr VARCHAR(100) NOT NULL,
    job_type VARCHAR(100) NOT NULL,
    payload JSON NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    next_fire_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_schedules_owner FOREIGN KEY (owner_id) REFERENCES users(id)
);

CREATE TABLE jobs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    type VARCHAR(100) NOT NULL,
    payload JSON NOT NULL,
    status VARCHAR(32) NOT NULL,
    priority INT NOT NULL DEFAULT 0,
    run_at DATETIME(6) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 3,
    idempotency_key VARCHAR(128) NOT NULL,
    locked_by VARCHAR(128) NULL,
    locked_until DATETIME(6) NULL,
    last_error TEXT NULL,
    schedule_id BIGINT NULL,
    scheduled_for DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_jobs_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT fk_jobs_schedule FOREIGN KEY (schedule_id) REFERENCES schedules(id),
    CONSTRAINT uk_jobs_owner_idempotency UNIQUE (owner_id, idempotency_key),
    CONSTRAINT uk_jobs_schedule_firing UNIQUE (schedule_id, scheduled_for)
);

-- Indexes for SKIP LOCKED worker claiming and expired-lease reaping
CREATE INDEX idx_jobs_claim ON jobs (status, run_at, priority);
CREATE INDEX idx_jobs_reaper ON jobs (status, locked_until);

CREATE TABLE job_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    attempt_no INT NOT NULL,
    worker_id VARCHAR(128) NOT NULL,
    started_at DATETIME(6) NOT NULL,
    finished_at DATETIME(6) NOT NULL,
    outcome VARCHAR(32) NOT NULL,
    error TEXT NULL,
    CONSTRAINT fk_attempts_job FOREIGN KEY (job_id) REFERENCES jobs(id)
);

CREATE INDEX idx_attempts_job_id ON job_attempts (job_id);

-- Lock table required by ShedLock JDBC leader election
CREATE TABLE shedlock (
    name VARCHAR(64) NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP(3) NOT NULL,
    locked_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    locked_by VARCHAR(255) NOT NULL
);
