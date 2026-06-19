package com.example.asyncbanking.service;

import com.example.asyncbanking.job.JobExecutionHistory;
import com.example.asyncbanking.job.JobStatus;
import com.example.asyncbanking.repository.JobExecutionHistoryRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobHistoryService {

    private final JobExecutionHistoryRepository historyRepository;

    public JobHistoryService(JobExecutionHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void append(UUID jobId, JobStatus status, String message, int attempt) {
        historyRepository.save(new JobExecutionHistory(jobId, status, message, attempt));
    }
}
