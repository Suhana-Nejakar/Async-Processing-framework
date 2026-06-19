CREATE TABLE IF NOT EXISTS async_jobs (
    id BINARY(16) NOT NULL PRIMARY KEY,
    job_type VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL,
    requested_by VARCHAR(120) NOT NULL,
    payload_json JSON NULL,
    progress_percent INT NOT NULL,
    attempts INT NOT NULL,
    max_attempts INT NOT NULL,
    cancellation_requested BOOLEAN NOT NULL,
    result_message VARCHAR(1000) NULL,
    error_message VARCHAR(2000) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    started_at TIMESTAMP(6) NULL,
    completed_at TIMESTAMP(6) NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NULL,
    INDEX idx_async_jobs_status (status),
    INDEX idx_async_jobs_type_created (job_type, created_at),
    INDEX idx_async_jobs_requested_by (requested_by)
);

CREATE TABLE IF NOT EXISTS job_execution_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    job_id BINARY(16) NOT NULL,
    status VARCHAR(30) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    attempt INT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    INDEX idx_job_history_job_created (job_id, created_at),
    CONSTRAINT fk_job_history_job FOREIGN KEY (job_id) REFERENCES async_jobs (id)
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    job_id BINARY(16) NULL,
    action VARCHAR(80) NOT NULL,
    actor VARCHAR(120) NOT NULL,
    details VARCHAR(1000) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    INDEX idx_audit_job_created (job_id, created_at),
    INDEX idx_audit_action_created (action, created_at)
);
