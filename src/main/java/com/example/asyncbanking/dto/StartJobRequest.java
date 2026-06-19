package com.example.asyncbanking.dto;

import com.example.asyncbanking.job.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record StartJobRequest(
        @NotNull JobType jobType,
        @NotBlank @Size(max = 120) String requestedBy,
        Map<String, Object> payload) {
}
