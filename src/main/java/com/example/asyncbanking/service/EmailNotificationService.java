package com.example.asyncbanking.service;

import java.util.concurrent.CompletableFuture;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    @Async("bankingTaskExecutor")
    public CompletableFuture<Void> sendAsync(String recipient, String subject, String body) {
        try {
            Thread.sleep(150);
            return CompletableFuture.completedFuture(null);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return CompletableFuture.failedFuture(new JobCancellationException("Email notification interrupted"));
        }
    }
}
