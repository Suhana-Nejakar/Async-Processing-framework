package com.example.asyncbanking.job;

public enum JobStatus {
    SUBMITTED,
    RUNNING,
    RETRYING,
    COMPLETED,
    FAILED,
    CANCELLING,
    CANCELLED
}
