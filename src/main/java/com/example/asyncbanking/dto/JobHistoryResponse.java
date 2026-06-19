package com.example.asyncbanking.dto;

import com.example.asyncbanking.job.JobExecutionHistory;
import com.example.asyncbanking.job.JobStatus;
import java.time.Instant;
import java.util.UUID;

public record JobHistoryResponse(
        Long id,
        UUID jobId,
        JobStatus status,
        String message,
        int attempt,
        Instant createdAt) {

    public static JobHistoryResponse from(JobExecutionHistory history) {
        return new JobHistoryResponse(
                history.getId(),
                history.getJobId(),
                history.getStatus(),
                history.getMessage(),
                history.getAttempt(),
                history.getCreatedAt());
    }
}
