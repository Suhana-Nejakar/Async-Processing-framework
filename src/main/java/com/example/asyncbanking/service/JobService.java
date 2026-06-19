package com.example.asyncbanking.service;

import com.example.asyncbanking.config.AsyncExecutorProperties;
import com.example.asyncbanking.dto.JobHistoryResponse;
import com.example.asyncbanking.dto.JobResponse;
import com.example.asyncbanking.dto.PageResponse;
import com.example.asyncbanking.dto.StartJobRequest;
import com.example.asyncbanking.exception.JobSubmissionException;
import com.example.asyncbanking.exception.ResourceNotFoundException;
import com.example.asyncbanking.job.AsyncJob;
import com.example.asyncbanking.job.JobStatus;
import com.example.asyncbanking.repository.AsyncJobRepository;
import com.example.asyncbanking.repository.JobExecutionHistoryRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobService {

    private static final EnumSet<JobStatus> ACTIVE_STATUSES = EnumSet.of(
            JobStatus.SUBMITTED,
            JobStatus.RUNNING,
            JobStatus.RETRYING,
            JobStatus.CANCELLING);

    private final AsyncJobRepository jobRepository;
    private final JobExecutionHistoryRepository historyRepository;
    private final AsyncJobWorker asyncJobWorker;
    private final JobStateService jobStateService;
    private final JobHistoryService historyService;
    private final AuditService auditService;
    private final AsyncExecutorProperties properties;
    private final ObjectMapper objectMapper;
    private final ConcurrentMap<UUID, CompletableFuture<Void>> runningFutures = new ConcurrentHashMap<>();

    public JobService(
            AsyncJobRepository jobRepository,
            JobExecutionHistoryRepository historyRepository,
            AsyncJobWorker asyncJobWorker,
            JobStateService jobStateService,
            JobHistoryService historyService,
            AuditService auditService,
            AsyncExecutorProperties properties,
            ObjectMapper objectMapper) {
        this.jobRepository = jobRepository;
        this.historyRepository = historyRepository;
        this.asyncJobWorker = asyncJobWorker;
        this.jobStateService = jobStateService;
        this.historyService = historyService;
        this.auditService = auditService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public JobResponse start(StartJobRequest request) {
        UUID jobId = UUID.randomUUID();
        String payloadJson = serializePayload(request);
        AsyncJob job = new AsyncJob(jobId, request.jobType(), request.requestedBy(), payloadJson, properties.getMaxAttempts());
        AsyncJob saved = jobRepository.save(job);
        historyService.append(jobId, JobStatus.SUBMITTED, "Job submitted", 0);
        auditService.record(jobId, "JOB_SUBMITTED", request.requestedBy(), request.jobType().name());

        dispatch(jobId);

        return JobResponse.from(saved);
    }

    public void resume(UUID jobId) {
        dispatch(jobId);
    }

    @Transactional(readOnly = true)
    public JobResponse get(UUID jobId) {
        return JobResponse.from(load(jobId));
    }

    public JobResponse cancel(UUID jobId, String actor) {
        jobStateService.requestCancellation(jobId, actor);
        CompletableFuture<Void> future = runningFutures.get(jobId);
        if (future != null) {
            future.cancel(true);
        }
        return get(jobId);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> running() {
        return jobRepository.findByStatusInOrderByCreatedAtAsc(ACTIVE_STATUSES)
                .stream()
                .map(JobResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> history(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        var result = jobRepository.findAllByOrderByCreatedAtDesc(pageable);
        return new PageResponse<>(
                result.getContent().stream().map(JobResponse::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<JobHistoryResponse> events(UUID jobId) {
        if (!jobRepository.existsById(jobId)) {
            throw new ResourceNotFoundException("Job not found: " + jobId);
        }
        return historyRepository.findByJobIdOrderByCreatedAtAsc(jobId)
                .stream()
                .map(JobHistoryResponse::from)
                .toList();
    }

    private String serializePayload(StartJobRequest request) {
        if (request.payload() == null || request.payload().isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(request.payload());
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Invalid payload", ex);
        }
    }

    private AsyncJob load(UUID jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));
    }

    private void dispatch(UUID jobId) {
        try {
            CompletableFuture<Void> future = asyncJobWorker.execute(jobId);
            runningFutures.put(jobId, future);
            future.whenComplete((ignored, throwable) -> runningFutures.remove(jobId));
        } catch (TaskRejectedException ex) {
            String message = "Async executor rejected the job. Try again later.";
            jobStateService.failSubmission(jobId, message);
            throw new JobSubmissionException(message, ex);
        }
    }
}
