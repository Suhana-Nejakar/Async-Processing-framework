package com.example.asyncbanking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.asyncbanking.config.AsyncExecutorProperties;
import com.example.asyncbanking.dto.StartJobRequest;
import com.example.asyncbanking.job.AsyncJob;
import com.example.asyncbanking.job.JobStatus;
import com.example.asyncbanking.job.JobType;
import com.example.asyncbanking.repository.AsyncJobRepository;
import com.example.asyncbanking.repository.JobExecutionHistoryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private AsyncJobRepository jobRepository;

    @Mock
    private JobExecutionHistoryRepository historyRepository;

    @Mock
    private AsyncJobWorker asyncJobWorker;

    @Mock
    private JobStateService jobStateService;

    @Mock
    private JobHistoryService historyService;

    @Mock
    private AuditService auditService;

    private final AsyncExecutorProperties properties = new AsyncExecutorProperties();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private JobService jobService;

    @Test
    void startPersistsJobAndDispatchesWorker() {
        properties.setMaxAttempts(3);
        when(jobRepository.save(any(AsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(asyncJobWorker.execute(any(UUID.class))).thenReturn(CompletableFuture.completedFuture(null));
        jobService = new JobService(
                jobRepository,
                historyRepository,
                asyncJobWorker,
                jobStateService,
                historyService,
                auditService,
                properties,
                objectMapper);

        var response = jobService.start(new StartJobRequest(
                JobType.REPORT_GENERATION,
                "ops-user",
                Map.of("accountId", "A-100")));

        assertThat(response.status()).isEqualTo(JobStatus.SUBMITTED);
        assertThat(response.jobType()).isEqualTo(JobType.REPORT_GENERATION);
        assertThat(response.maxAttempts()).isEqualTo(3);

        ArgumentCaptor<UUID> jobId = ArgumentCaptor.forClass(UUID.class);
        verify(asyncJobWorker).execute(jobId.capture());
        assertThat(jobId.getValue()).isEqualTo(response.id());
        verify(historyService).append(response.id(), JobStatus.SUBMITTED, "Job submitted", 0);
        verify(auditService).record(response.id(), "JOB_SUBMITTED", "ops-user", "REPORT_GENERATION");
    }

    @Test
    void cancelRequestsCancellationAndReturnsLatestJob() {
        UUID jobId = UUID.randomUUID();
        AsyncJob job = new AsyncJob(jobId, JobType.BULK_CUSTOMER_IMPORT, "admin", null, 2);
        job.requestCancellation();
        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        jobService = new JobService(
                jobRepository,
                historyRepository,
                asyncJobWorker,
                jobStateService,
                historyService,
                auditService,
                properties,
                objectMapper);

        var response = jobService.cancel(jobId, "admin");

        assertThat(response.status()).isEqualTo(JobStatus.CANCELLING);
        verify(jobStateService).requestCancellation(jobId, "admin");
    }
}
