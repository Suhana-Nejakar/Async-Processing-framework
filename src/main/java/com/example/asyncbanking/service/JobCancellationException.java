package com.example.asyncbanking.service;

public class JobCancellationException extends RuntimeException {

    public JobCancellationException(String message) {
        super(message);
    }
}
