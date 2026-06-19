package com.example.asyncbanking.repository;

import com.example.asyncbanking.job.JobExecutionHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobExecutionHistoryRepository extends JpaRepository<JobExecutionHistory, Long> {

    List<JobExecutionHistory> findByJobIdOrderByCreatedAtAsc(UUID jobId);
}
