package com.example.asyncbanking.monitoring;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

@Component
public class AsyncExecutorMetrics {

    public AsyncExecutorMetrics(MeterRegistry meterRegistry, ThreadPoolTaskExecutor bankingTaskExecutor) {
        ThreadPoolExecutor executor = bankingTaskExecutor.getThreadPoolExecutor();
        Gauge.builder("banking.async.pool.active", executor, ThreadPoolExecutor::getActiveCount)
                .description("Active async banking worker threads")
                .register(meterRegistry);
        Gauge.builder("banking.async.pool.size", executor, ThreadPoolExecutor::getPoolSize)
                .description("Current async banking worker pool size")
                .register(meterRegistry);
        Gauge.builder("banking.async.queue.size", executor, value -> value.getQueue().size())
                .description("Queued async banking jobs")
                .register(meterRegistry);
        Gauge.builder("banking.async.completed", executor, ThreadPoolExecutor::getCompletedTaskCount)
                .description("Completed async banking executor tasks")
                .register(meterRegistry);
    }
}
