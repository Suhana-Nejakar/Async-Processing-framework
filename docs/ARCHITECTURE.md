# Architecture Document

## Overview

The framework accepts banking work through REST APIs, records a durable `async_jobs` row, and dispatches execution to a Spring `ThreadPoolTaskExecutor` through `@Async`. Users receive an immediate `201 Created` response while long-running processing continues in background threads.

No messaging platform is used. MySQL is the system of record for job state, execution events, and audit logs.

## Components

`JobController`

Exposes APIs to start jobs, get status, cancel jobs, list running jobs, view job history, and inspect execution events.

`JobService`

Creates job records, dispatches `CompletableFuture` work, tracks local futures for best-effort cancellation, and reads status/history.

`AsyncJobWorker`

Runs the background job with `@Async("bankingTaskExecutor")`. It processes jobs in checkpoints so cancellation and progress are visible in the database.

`JobStateService`

Owns transactional state transitions: start attempt, progress update, retrying, failed, completed, cancelling, and cancelled.

`BankingTaskProcessor`

Represents the business workload for report generation, email notification batches, bulk imports, and statement generation.

`AuditService` and `JobHistoryService`

Persist immutable operational records for compliance, troubleshooting, and execution traceability.

## Thread Pool Strategy

The `bankingTaskExecutor` is configured in `application.properties`:

```properties
banking.async.core-pool-size=8
banking.async.max-pool-size=32
banking.async.queue-capacity=250
banking.async.keep-alive-seconds=60
banking.async.max-attempts=3
banking.async.retry-backoff-millis=1500
```

The queue absorbs short bursts. Once the queue is full, the executor rejects submissions and the API returns `429 Too Many Requests`.

## Retry and Recovery

Each attempt increments `async_jobs.attempts`. Failures move the job to `RETRYING` until `max_attempts` is reached. Permanent failures move to `FAILED` with `error_message` populated. Every transition is recorded in `job_execution_history`.

Because state is persisted, failed and cancelled jobs remain queryable after restarts. A production deployment can add a small startup reconciler to requeue `SUBMITTED`, `RUNNING`, or `RETRYING` jobs that were interrupted by a node restart.

## Cancellation

Cancellation sets `cancellation_requested=true` and `status=CANCELLING`. The worker checks this flag between processing steps and then moves the job to `CANCELLED`. The service also cancels the local `CompletableFuture` when the job is still running on the current node.

## Monitoring

Spring Boot Actuator exposes health, metrics, thread dumps, and Prometheus metrics. Custom gauges include:

```text
banking.async.pool.active
banking.async.pool.size
banking.async.queue.size
banking.async.completed
```

## Database Tables

`async_jobs`

Current job state and user-visible status.

`job_execution_history`

Append-only execution timeline for each job.

`audit_logs`

Compliance-oriented record of submissions, cancellations, completions, and failures.
