package com.example.asyncbanking;

import com.example.asyncbanking.config.AsyncExecutorProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
@EnableConfigurationProperties(AsyncExecutorProperties.class)
public class AsyncBankingApplication {

    public static void main(String[] args) {
        SpringApplication.run(AsyncBankingApplication.class, args);
    }
}
