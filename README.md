# Async Banking Processing Framework

Spring Boot-only asynchronous processing framework for long-running banking operations. It uses `@Async`, `CompletableFuture`, and `ThreadPoolTaskExecutor` with MySQL persistence for job status, retries, cancellation, audit logging, and execution history.

## Create Database

Run this once in MySQL:

```bash
mysql -u root -p < docs/mysql-create-database.sql
```

The script creates:

```text
database: async_banking
username: async_user
password: 12345678
```

Then update `src/main/resources/application.properties` to use that user:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/async_banking?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=async_user
spring.datasource.password=12345678
```

Spring Boot runs `src/main/resources/schema.sql` automatically on startup and creates the application tables.

## Run Locally

1. Make sure Java 17+ and Maven are installed:

```bash
java -version
mvn -version
```

2. Start MySQL.

3. Create the database using the command above.

4. Start the app:

```bash
mvn spring-boot:run
```

Swagger UI is available at:

```text
http://localhost:8080/swagger-ui.html
```

Actuator metrics are available at:

```text
http://localhost:8080/actuator/metrics
```

## Main APIs

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H 'Content-Type: application/json' \
  -d '{"jobType":"REPORT_GENERATION","requestedBy":"ops-user","payload":{"accountId":"A-100"}}'

curl http://localhost:8080/api/jobs/{jobId}

curl -X DELETE http://localhost:8080/api/jobs/{jobId}/cancel -H 'X-Actor: ops-user'

curl http://localhost:8080/api/jobs/running

curl http://localhost:8080/api/jobs/history

curl http://localhost:8080/api/jobs/{jobId}/events
```

Supported job types:

```text
REPORT_GENERATION
EMAIL_NOTIFICATION
BULK_CUSTOMER_IMPORT
STATEMENT_GENERATION
```

To test retry handling, submit a payload containing `"forceFailure": true`.
