package com.example.asyncbanking.dto;

import com.example.asyncbanking.job.AsyncJob;
import com.example.asyncbanking.job.JobStatus;
import com.example.asyncbanking.job.JobType;
import java.time.Instant;
import java.util.UUID;

public record JobResponse(
        UUID id,
        JobType jobType,
        JobStatus status,
        String requestedBy,
        int progressPercent,
        int attempts,
        int maxAttempts,
        boolean cancellationRequested,
        String resultMessage,
        String errorMessage,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt,
        Instant updatedAt) {

    public static JobResponse from(AsyncJob job) {
        return new JobResponse(
                job.getId(),
                job.getJobType(),
                job.getStatus(),
                job.getRequestedBy(),
                job.getProgressPercent(),
                job.getAttempts(),
                job.getMaxAttempts(),
                job.isCancellationRequested(),
                job.getResultMessage(),
                job.getErrorMessage(),
                job.getCreatedAt(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getUpdatedAt());
    }
}
