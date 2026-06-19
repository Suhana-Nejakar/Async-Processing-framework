package com.example.asyncbanking.service;

import com.example.asyncbanking.config.AsyncExecutorProperties;
import com.example.asyncbanking.job.AsyncJob;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncJobWorker {

    private static final Logger log = LoggerFactory.getLogger(AsyncJobWorker.class);

    private final BankingTaskProcessor taskProcessor;
    private final JobStateService jobStateService;
    private final AsyncExecutorProperties properties;

    public AsyncJobWorker(
            BankingTaskProcessor taskProcessor,
            JobStateService jobStateService,
            AsyncExecutorProperties properties) {
        this.taskProcessor = taskProcessor;
        this.jobStateService = jobStateService;
        this.properties = properties;
    }

    @Async("bankingTaskExecutor")
    public CompletableFuture<Void> execute(UUID jobId) {
        try {
            executeWithRetry(jobId);
            return CompletableFuture.completedFuture(null);
        } catch (Exception ex) {
            log.error("Async job {} ended unexpectedly", jobId, ex);
            return CompletableFuture.failedFuture(ex);
        }
    }

    private void executeWithRetry(UUID jobId) {
        boolean finished = false;
        while (!finished) {
            AsyncJob job = jobStateService.startAttempt(jobId);
            try {
                runTask(jobId, job);
                jobStateService.complete(jobId, taskProcessor.successMessage(job.getJobType()));
                finished = true;
            } catch (JobCancellationException ex) {
                jobStateService.cancel(jobId, ex.getMessage());
                finished = true;
            } catch (Exception ex) {
                finished = jobStateService.handleFailure(jobId, ex);
                if (!finished) {
                    backoff();
                }
            }
        }
    }

    private void runTask(UUID jobId, AsyncJob startedJob) {
        int steps = taskProcessor.stepCount(startedJob.getJobType());
        for (int step = 1; step <= steps; step++) {
            AsyncJob current = jobStateService.checkpoint(jobId);
            taskProcessor.processStep(current, step);
            int progress = (int) Math.round((step * 100.0) / steps);
            jobStateService.updateProgress(jobId, progress);
        }
    }

    private void backoff() {
        try {
            Thread.sleep(properties.getRetryBackoffMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new JobCancellationException("Interrupted while waiting to retry");
        }
    }

}
