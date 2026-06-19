package com.example.asyncbanking.controller;

import com.example.asyncbanking.dto.JobHistoryResponse;
import com.example.asyncbanking.dto.JobResponse;
import com.example.asyncbanking.dto.PageResponse;
import com.example.asyncbanking.dto.StartJobRequest;
import com.example.asyncbanking.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Async Jobs", description = "Banking asynchronous processing APIs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping
    @Operation(summary = "Start Async Job")
    public ResponseEntity<JobResponse> start(@Valid @RequestBody StartJobRequest request) {
        JobResponse response = jobService.start(request);
        return ResponseEntity.created(URI.create("/api/jobs/" + response.id())).body(response);
    }

    @GetMapping("/{jobId}")
    @Operation(summary = "Get Job Status")
    public JobResponse get(@PathVariable UUID jobId) {
        return jobService.get(jobId);
    }

    @DeleteMapping("/{jobId}/cancel")
    @Operation(summary = "Cancel Job")
    public JobResponse cancel(
            @PathVariable UUID jobId,
            @RequestHeader(value = "X-Actor", defaultValue = "api-user") String actor) {
        return jobService.cancel(jobId, actor);
    }

    @GetMapping("/running")
    @Operation(summary = "List Running Jobs")
    public List<JobResponse> running() {
        return jobService.running();
    }

    @GetMapping("/history")
    @Operation(summary = "View Job History")
    public PageResponse<JobResponse> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return jobService.history(page, size);
    }

    @GetMapping("/{jobId}/events")
    @Operation(summary = "View Job Execution Events")
    public List<JobHistoryResponse> events(@PathVariable UUID jobId) {
        return jobService.events(jobId);
    }
}
