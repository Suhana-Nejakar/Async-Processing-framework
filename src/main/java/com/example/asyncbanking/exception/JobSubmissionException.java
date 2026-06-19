package com.example.asyncbanking.exception;

public class JobSubmissionException extends RuntimeException {

    public JobSubmissionException(String message, Throwable cause) {
        super(message, cause);
    }
}
