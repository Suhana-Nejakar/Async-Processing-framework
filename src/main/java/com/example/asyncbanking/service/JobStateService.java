package com.example.asyncbanking.service;

import com.example.asyncbanking.exception.ResourceNotFoundException;
import com.example.asyncbanking.job.AsyncJob;
import com.example.asyncbanking.job.JobStatus;
import com.example.asyncbanking.repository.AsyncJobRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobStateService {

    private final AsyncJobRepository jobRepository;
    private final JobHistoryService historyService;
    private final AuditService auditService;

    public JobStateService(
            AsyncJobRepository jobRepository,
            JobHistoryService historyService,
            AuditService auditService) {
        this.jobRepository = jobRepository;
        this.historyService = historyService;
        this.auditService = auditService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AsyncJob startAttempt(UUID jobId) {
        AsyncJob job = load(jobId);
        if (job.isCancellationRequested()) {
            throw new JobCancellationException("Job was cancelled before execution");
        }
        job.incrementAttempts();
        job.setStatus(JobStatus.RUNNING);
        job.setProgressPercent(0);
        job.setStartedAt(job.getStartedAt() == null ? Instant.now() : job.getStartedAt());
        job.setErrorMessage(null);
        AsyncJob saved = jobRepository.save(job);
        historyService.append(jobId, JobStatus.RUNNING, "Attempt " + saved.getAttempts() + " started", saved.getAttempts());
        return saved;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public AsyncJob checkpoint(UUID jobId) {
        AsyncJob job = load(jobId);
        if (job.isCancellationRequested() || Thread.currentThread().isInterrupted()) {
            throw new JobCancellationException("Job cancellation requested");
        }
        return job;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateProgress(UUID jobId, int progress) {
        AsyncJob job = load(jobId);
        job.setProgressPercent(progress);
        jobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(UUID jobId, String message) {
        AsyncJob job = load(jobId);
        job.setStatus(JobStatus.COMPLETED);
        job.setProgressPercent(100);
        job.setCompletedAt(Instant.now());
        job.setResultMessage(message);
        jobRepository.save(job);
        historyService.append(jobId, JobStatus.COMPLETED, message, job.getAttempts());
        auditService.record(jobId, "JOB_COMPLETED", "system", message);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void cancel(UUID jobId, String message) {
        AsyncJob job = load(jobId);
        job.setStatus(JobStatus.CANCELLED);
        job.setCompletedAt(Instant.now());
        job.setResultMessage(message);
        jobRepository.save(job);
        historyService.append(jobId, JobStatus.CANCELLED, message, job.getAttempts());
        auditService.record(jobId, "JOB_CANCELLED", "system", message);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean handleFailure(UUID jobId, Exception ex) {
        AsyncJob job = load(jobId);
        String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        job.setErrorMessage(message);

        if (job.getAttempts() < job.getMaxAttempts()) {
            job.setStatus(JobStatus.RETRYING);
            jobRepository.save(job);
            historyService.append(jobId, JobStatus.RETRYING, "Retry scheduled after failure: " + message, job.getAttempts());
            return false;
        }

        job.setStatus(JobStatus.FAILED);
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
        historyService.append(jobId, JobStatus.FAILED, "Job failed permanently: " + message, job.getAttempts());
        auditService.record(jobId, "JOB_FAILED", "system", message);
        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requestCancellation(UUID jobId, String actor) {
        AsyncJob job = load(jobId);
        if (job.getStatus() == JobStatus.COMPLETED || job.getStatus() == JobStatus.FAILED || job.getStatus() == JobStatus.CANCELLED) {
            return;
        }
        job.requestCancellation();
        jobRepository.save(job);
        historyService.append(jobId, JobStatus.CANCELLING, "Cancellation requested", job.getAttempts());
        auditService.record(jobId, "JOB_CANCELLATION_REQUESTED", actor, "Cancellation requested");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failSubmission(UUID jobId, String message) {
        AsyncJob job = load(jobId);
        job.setStatus(JobStatus.FAILED);
        job.setCompletedAt(Instant.now());
        job.setErrorMessage(message);
        jobRepository.save(job);
        historyService.append(jobId, JobStatus.FAILED, message, job.getAttempts());
        auditService.record(jobId, "JOB_REJECTED", "system", message);
    }

    private AsyncJob load(UUID jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));
    }
}
