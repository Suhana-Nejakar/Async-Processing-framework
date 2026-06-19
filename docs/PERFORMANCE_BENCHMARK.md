# Performance Benchmark Report

## Purpose

The framework is designed to return quickly from API requests while long-running banking operations continue in the background.

## Expected Runtime Characteristics

With default settings:

```text
core pool size: 8
max pool size: 32
queue capacity: 250
max attempts: 3
retry backoff: 1500 ms
```

Expected behavior on a typical developer machine:

```text
POST /api/jobs response time: < 100 ms excluding database latency
GET /api/jobs/{id} response time: < 50 ms excluding database latency
Maximum active workers: 32
Queued jobs before rejection: 250
Rejected submissions: HTTP 429
```

## Benchmark Procedure

1. Start MySQL and the Spring Boot application.
2. Submit 100 jobs with mixed job types.
3. Track API latency with a load tool such as `hey`, `wrk`, JMeter, or Gatling.
4. Monitor executor metrics:

```text
/actuator/metrics/banking.async.pool.active
/actuator/metrics/banking.async.queue.size
/actuator/metrics/banking.async.completed
```

5. Tune `core-pool-size`, `max-pool-size`, and `queue-capacity` based on CPU, database pressure, and downstream service limits.

## Tuning Guidance

For CPU-heavy statement/report rendering, keep `max-pool-size` close to available cores.

For I/O-heavy email/report export workloads, a larger pool may help, but downstream database and SMTP/report-storage limits should cap concurrency.

Use queue capacity as a back-pressure control. A very large queue improves acceptance rate but increases wait time and memory pressure.
