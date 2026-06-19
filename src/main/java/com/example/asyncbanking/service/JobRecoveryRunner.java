package com.example.asyncbanking.service;

import com.example.asyncbanking.job.JobStatus;
import com.example.asyncbanking.repository.AsyncJobRepository;
import java.util.EnumSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class JobRecoveryRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(JobRecoveryRunner.class);

    private final AsyncJobRepository jobRepository;
    private final JobService jobService;
    private final JobHistoryService historyService;
    private final JobStateService jobStateService;

    public JobRecoveryRunner(
            AsyncJobRepository jobRepository,
            JobService jobService,
            JobHistoryService historyService,
            JobStateService jobStateService) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.historyService = historyService;
        this.jobStateService = jobStateService;
    }

    @Override
    public void run(ApplicationArguments args) {
        var recoverableStatuses = EnumSet.of(JobStatus.SUBMITTED, JobStatus.RUNNING, JobStatus.RETRYING);
        var jobs = jobRepository.findByStatusInOrderByCreatedAtAsc(recoverableStatuses);
        for (var job : jobs) {
            log.info("Recovering async job {} with status {}", job.getId(), job.getStatus());
            historyService.append(job.getId(), JobStatus.RETRYING, "Job recovered after application startup", job.getAttempts());
            if (job.getAttempts() >= job.getMaxAttempts()) {
                jobStateService.handleFailure(job.getId(), new IllegalStateException("Application restarted after retry limit was reached"));
                continue;
            }
            jobService.resume(job.getId());
        }
    }
}
