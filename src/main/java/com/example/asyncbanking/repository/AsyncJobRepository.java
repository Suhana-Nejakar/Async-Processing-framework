package com.example.asyncbanking.repository;

import com.example.asyncbanking.job.AsyncJob;
import com.example.asyncbanking.job.JobStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsyncJobRepository extends JpaRepository<AsyncJob, UUID> {

    List<AsyncJob> findByStatusInOrderByCreatedAtAsc(Collection<JobStatus> statuses);

    Page<AsyncJob> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
