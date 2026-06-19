package com.example.asyncbanking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.asyncbanking.dto.JobResponse;
import com.example.asyncbanking.job.JobStatus;
import com.example.asyncbanking.job.JobType;
import com.example.asyncbanking.service.JobService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(JobController.class)
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JobService jobService;

    @Test
    void startJobReturnsCreatedResponse() throws Exception {
        UUID jobId = UUID.randomUUID();
        when(jobService.start(any())).thenReturn(response(jobId, JobStatus.SUBMITTED));

        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "jobType": "REPORT_GENERATION",
                                  "requestedBy": "ops-user",
                                  "payload": {"accountId": "A-100"}
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/jobs/" + jobId))
                .andExpect(jsonPath("$.id").value(jobId.toString()))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void runningJobsReturnsActiveJobs() throws Exception {
        UUID jobId = UUID.randomUUID();
        when(jobService.running()).thenReturn(List.of(response(jobId, JobStatus.RUNNING)));

        mockMvc.perform(get("/api/jobs/running"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(jobId.toString()))
                .andExpect(jsonPath("$[0].status").value("RUNNING"));
    }

    private JobResponse response(UUID jobId, JobStatus status) {
        return new JobResponse(
                jobId,
                JobType.REPORT_GENERATION,
                status,
                "ops-user",
                0,
                0,
                3,
                false,
                null,
                null,
                null,
                null,
                null,
                null);
    }
}
