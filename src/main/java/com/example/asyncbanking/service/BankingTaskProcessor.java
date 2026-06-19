package com.example.asyncbanking.service;

import com.example.asyncbanking.job.AsyncJob;
import com.example.asyncbanking.job.JobType;
import java.time.Duration;
import org.springframework.stereotype.Service;

@Service
public class BankingTaskProcessor {

    public int stepCount(JobType jobType) {
        return switch (jobType) {
            case REPORT_GENERATION -> 6;
            case EMAIL_NOTIFICATION -> 4;
            case BULK_CUSTOMER_IMPORT -> 8;
            case STATEMENT_GENERATION -> 7;
        };
    }

    public void processStep(AsyncJob job, int step) {
        switch (job.getJobType()) {
            case REPORT_GENERATION -> simulate("report page aggregation", Duration.ofMillis(300));
            case EMAIL_NOTIFICATION -> simulate("email batch send", Duration.ofMillis(180));
            case BULK_CUSTOMER_IMPORT -> simulate("customer import validation", Duration.ofMillis(250));
            case STATEMENT_GENERATION -> simulate("statement rendering", Duration.ofMillis(280));
        }

        if (job.getPayloadJson() != null && job.getPayloadJson().contains("\"forceFailure\":true") && step == 1) {
            throw new IllegalStateException("Forced task failure requested by payload");
        }
    }

    public String successMessage(JobType jobType) {
        return switch (jobType) {
            case REPORT_GENERATION -> "Report generated and stored";
            case EMAIL_NOTIFICATION -> "Email notifications sent";
            case BULK_CUSTOMER_IMPORT -> "Bulk customer import processed";
            case STATEMENT_GENERATION -> "Statements generated";
        };
    }

    private void simulate(String operation, Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new JobCancellationException("Interrupted during " + operation);
        }
    }
}
