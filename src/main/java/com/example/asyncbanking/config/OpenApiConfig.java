package com.example.asyncbanking.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI asyncBankingOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Async Banking Processing API")
                        .version("v1")
                        .description("Spring Boot only asynchronous job framework using @Async, CompletableFuture, and ThreadPoolTaskExecutor."));
    }
}
