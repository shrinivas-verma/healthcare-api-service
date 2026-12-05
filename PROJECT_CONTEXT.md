# Healthcare Enterprise File Processing Platform — Technical Handoff

## 1. Project objective

I am building an enterprise-style healthcare application using Java, Spring Boot, Kafka and AWS S3.

The application should support:

- Asynchronous Excel file processing.
- Healthcare eligibility, claims and other healthcare data processing.
- File extension, size, content, checksum and antivirus validation.
- Excel parsing using Apache POI.
- Healthcare business validation and database persistence.
- Excel report generation using predefined templates stored in S3.
- Email notifications after processing and report generation.
- Immediate and scheduled processing.
- User-configurable daily, weekly, monthly and yearly schedules using Quartz and cron expressions.
- Multi-tenant security with organizations and role-based access control.
- Reliable event delivery using the Transactional Outbox Pattern.
- Docker, Kubernetes, Terraform and CI/CD.

This is a personal learning and portfolio project, but I want to follow enterprise engineering practices rather than build a basic CRUD application.

## 2. Technology stack

### Backend

- Java 25 (Maven compiler target)
- Locally installed JDK 26
- Spring Boot 4.1.1
- Spring Framework 7.0.9
- Spring Security
- Spring Data JPA
- Hibernate 7.4.5
- PostgreSQL
- Flyway
- Spring Kafka
- Jackson 3
- JWT using JJWT 0.12.6
- BCrypt password encoding
- Lombok
- Spring Boot Actuator
- Maven

### Infrastructure

- Confluent Kafka using Docker
- AWS S3 SDK v2
- AWS S3 Transfer Manager
- Docker Compose
- Kubernetes — planned
- Terraform — planned
- Jenkins or GitHub Actions — planned
- AWS EC2 — planned
- AWS RDS or containerized PostgreSQL — undecided

### Future libraries and tools

- Apache POI
- ClamAV or another antivirus scanning solution
- Quartz
- MailHog or Mailpit
- OpenTelemetry
- Splunk or another centralized logging platform

### Testing

- JUnit
- Mockito
- Testcontainers
- PostgreSQL Testcontainers
- Kafka Testcontainers — planned

## 3. Microservice architecture

The project will initially use six separate GitHub repositories.

### 1. healthcare-api-service

Responsibilities:

- REST APIs
- Authentication and authorization
- Organization and user management
- File upload initiation
- S3 upload
- File metadata persistence
- Processing job creation
- Transactional outbox
- Kafka event publishing
- Job status queries
- Future schedule and report APIs
- Future consumption of processing-result events

This is the service currently being developed.

### 2. healthcare-file-processing-service

Responsibilities:

- Consume Kafka file-uploaded events.
- Retrieve files from S3.
- Verify file integrity using SHA-256.
- Validate extension, size and actual file content.
- Perform antivirus scanning.
- Validate Excel workbook structure.
- Parse Excel using Apache POI.
- Route processing according to JobType.
- Perform healthcare business validations.
- Persist healthcare data.
- Publish processing-result events.
- Implement consumer-side idempotency.

Not yet created.

### 3. healthcare-report-service

Responsibilities:

- Consume report-generation events.
- Retrieve Excel templates from S3.
- Query required healthcare data.
- Generate Excel reports using Apache POI.
- Upload generated reports to S3.
- Publish report-generation results.

### 4. healthcare-notification-service

Responsibilities:

- Consume notification events.
- Send processing success/failure emails.
- Send report availability emails.
- Send organization administrator activation emails.

Use a local test SMTP server initially.

### 5. healthcare-scheduler-service

Responsibilities:

- Quartz scheduling.
- User-configurable cron expressions.
- Daily, weekly, monthly and yearly scheduling.
- Scheduled file processing.
- Scheduled report generation.
- Trigger processing through Kafka.

Spring @Scheduled is used for internal outbox polling. Quartz is reserved for business-level scheduling.

### 6. healthcare-platform-infrastructure

Infrastructure repository, not a Spring Boot microservice.

Proposed structure:

```text
healthcare-platform-infrastructure/
├── docker/
├── terraform/
│   └── aws/
├── kubernetes/
│   ├── api-service/
│   ├── processing-service/
│   ├── report-service/
│   ├── notification-service/
│   └── scheduler-service/
├── helm/
└── pipelines/
```

## 4. Deployment strategy

The project should remain free or extremely inexpensive.

Decisions:

- Maintain separate GitHub repositories.
- Build separate Docker images for each microservice.
- Use Docker Compose during local development.
- Learn Kubernetes and use Kubernetes service discovery.
- Avoid Eureka and hardcoded service addresses.
- Use environment variables for environment-specific configuration.
- Initially consider self-managed Kafka and PostgreSQL rather than expensive managed infrastructure.
- Use AWS S3 for persistent file and template storage.
- Consider single-node Kubernetes on EC2, or multiple instances when required.

The eventual objective is an automated pipeline that:

1. Creates AWS infrastructure using Terraform.
2. Builds or retrieves Docker images.
3. Deploys the microservices.
4. Seeds demonstration data.
5. Allows the application to run for approximately three hours.
6. Tears down temporary AWS infrastructure.

Permanent PostgreSQL data retention is not important for demonstrations.

S3 storage requirements should initially remain below approximately 200 MB.

AWS costs and free-tier eligibility must be verified before deployment. Do not assume that the infrastructure is guaranteed to be free.

Use synthetic healthcare data only.

## 5. Current API service package structure

Base package:

`com.shrinivas.healthcare_api_service`

Known and intended structure:

```text
healthcare-api-service/
├── pom.xml
├── .env
├── .gitignore
├── src/
│   ├── main/
│   │   ├── java/com/shrinivas/healthcare_api_service/
│   │   │   ├── HealthcareApiServiceApplication.java
│   │   │   ├── bootstrap/
│   │   │   │   └── SecurityBootstrap.java
│   │   │   ├── config/
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── KafkaConfig.java
│   │   │   │   ├── SchedulingConfig.java
│   │   │   │   └── OutboxExecutorConfig.java
│   │   │   ├── constant/
│   │   │   │   └── OutboxConstants.java
│   │   │   ├── controller/
│   │   │   │   ├── UserController.java
│   │   │   │   └── FileController.java
│   │   │   ├── dto/
│   │   │   │   ├── FileUploadedEventPayload.java
│   │   │   │   └── response/
│   │   │   │       └── FileUploadResponse.java
│   │   │   ├── enums/
│   │   │   │   ├── RoleName.java
│   │   │   │   ├── FileStatus.java
│   │   │   │   ├── JobStatus.java
│   │   │   │   ├── JobType.java
│   │   │   │   ├── JobPriority.java
│   │   │   │   └── OutboxEventStatus.java
│   │   │   ├── exception/
│   │   │   ├── filters/
│   │   │   │   └── JwtFilter.java
│   │   │   ├── model/
│   │   │   │   ├── FileEntity.java
│   │   │   │   ├── ProcessingJob.java
│   │   │   │   ├── OutboxEvent.java
│   │   │   │   ├── auth/
│   │   │   │   │   ├── Organization.java
│   │   │   │   │   ├── AppUser.java
│   │   │   │   │   ├── Role.java
│   │   │   │   │   └── UserRole.java
│   │   │   │   └── base/
│   │   │   │       ├── BaseEntity.java
│   │   │   │       └── BaseAuditableEntity.java
│   │   │   ├── repository/
│   │   │   │   ├── AppUserRepository.java
│   │   │   │   ├── OrganizationRepository.java
│   │   │   │   ├── RoleRepository.java
│   │   │   │   ├── UserRoleRepository.java
│   │   │   │   ├── FileRepository.java
│   │   │   │   ├── ProcessingJobRepository.java
│   │   │   │   └── OutboxEventRepository.java
│   │   │   └── service/
│   │   │       ├── UserService.java
│   │   │       ├── OrganizationService.java
│   │   │       ├── SecurityBootstrapService.java
│   │   │       ├── UserPrincipal.java
│   │   │       ├── MyUserDetailsService.java
│   │   │       ├── JwtService.java
│   │   │       ├── S3StorageService.java
│   │   │       ├── FileUploadService.java
│   │   │       ├── FilePersistenceService.java
│   │   │       ├── OutboxClaimService.java
│   │   │       ├── OutboxKafkaProducer.java
│   │   │       ├── OutboxPersistenceService.java
│   │   │       └── OutboxPublisherService.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-local.yml
│   │       └── db/migration/
│   └── test/
│       └── java/
│           ├── OutboxClaimServiceTest.java
│           └── OutboxPersistenceServiceTest.java
```

This is a consolidated structure, not a directly inspected repository listing. Some names, additional DTOs and actual package locations may differ.

## 6. Authentication and authorization

Implemented JWT-based stateless authentication.

Roles:

```java
public enum RoleName {
    SYSTEM_ADMIN,
    ORG_ADMIN,
    FILE_OPERATOR,
    REPORT_VIEWER,
    AUDITOR
}
```

Authorization model:

- SYSTEM organization is created during startup.
- SYSTEM_ADMIN belongs to SYSTEM.
- SYSTEM_ADMIN creates organizations.
- Creating an organization also creates a disabled ORG_ADMIN account.
- Organization administrators manage users belonging to their organization.
- ORG_ADMIN cannot create SYSTEM_ADMIN accounts.
- Organization membership must be validated to prevent cross-tenant access.
- User activation and password setup emails will be implemented later.

The Role table stores role information, while RoleName is a Java enum representing supported roles.

UserRole is a separate mapping entity with its own UUID primary key and a composite unique constraint on `(user_id, role_id)`.

Spring Security authorities use the `ROLE_` prefix.

Bootstrap uses ApplicationRunner invoking a separate transactional SecurityBootstrapService.

Current endpoints include:

```text
POST /login
POST /register/organization
POST /register/user
POST /files/upload
```

## 7. Database design

Flyway manages the schema.

Hibernate configuration:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    enabled: true
```

Do not modify already-applied Flyway migrations. Create new versioned migrations.

### organization

```text
id UUID PK
code VARCHAR UNIQUE
name VARCHAR
enabled BOOLEAN
created_at
updated_at
```

### app_user

```text
id UUID PK
username
email
password
enabled
organization_id FK
created_at
updated_at
```

Username is intended to be globally unique because JWT authentication identifies the user by username.

### role

```text
id UUID PK
name
description
```

### user_role

```text
id UUID PK
user_id FK
role_id FK
UNIQUE(user_id, role_id)
```

### file

Latest entity fields:

```text
id UUID PK
original_file_name
file_type
content_type
file_size
s3_bucket
s3_object_key UNIQUE
status
checksum
uploaded_at
organization_id FK
uploaded_by_user_id FK
created_at
updated_at
```

### processing_job

Latest entity fields:

```text
id UUID PK
file_id FK
job_type
status
priority
correlation_id
retry_count
error_code
error_message
started_at
completed_at
created_at
updated_at
```

Priority is represented using an enum in the latest Java model.

### outbox_event

```text
id UUID PK
aggregate_type
aggregate_id
event_type
payload JSONB
status
retry_count
published_at
last_error
next_attempt_at
locked_by
locked_until
claim_token UUID
created_at
updated_at
```

The latest outbox design uses persistent leases and claim tokens.

Verify the actual Flyway schema before generating further migrations, particularly nullable columns, indexes and error-message column length.

## 8. Entity ID and JSON mapping decisions

FileEntity, ProcessingJob and OutboxEvent use application-generated UUIDs.

They implement `Persistable<UUID>` to inform Spring Data JPA whether the entity is new.

```java
@Id
private UUID id;

@Transient
private boolean newEntity = true;

@Override
public boolean isNew() {
    return newEntity;
}

@PostPersist
@PostLoad
public void markNotNew() {
    this.newEntity = false;
}
```

Do not combine these manually assigned IDs with @GeneratedValue.

Outbox payload uses:

```java
@JdbcTypeCode(SqlTypes.JSON)
@Column(nullable = false, columnDefinition = "jsonb")
private Map<String, Object> payload;
```

Previously there were compatibility issues between Jackson 3 JsonNode and Hibernate's Jackson 2 JSON mapper.

The current solution is Map<String, Object>, which avoids dependence on either version's JsonNode implementation.

The application uses:

```java
import tools.jackson.databind.ObjectMapper;
```

JJWT still introduces Jackson 2 as a runtime dependency. Avoid blindly removing or excluding it.

## 9. Status enums

```java
public enum FileStatus {
    UPLOAD_INITIATED,
    UPLOADED,
    VALIDATING,
    VALID,
    INVALID,
    QUARANTINED,
    PROCESSING,
    PROCESSED,
    FAILED
}
```

```java
public enum JobStatus {
    CREATED,
    QUEUED,
    VALIDATING,
    PROCESSING,
    COMPLETED,
    FAILED,
    RETRYING,
    CANCELLED
}
```

```java
public enum OutboxEventStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
```

No separate PUBLISHING status is used.

A claimed event remains PENDING while its lease fields indicate that it is being handled by a publisher.

## 10. File upload workflow — implemented

FileUploadService.receiveFile(MultipartFile file, JobType jobType) is the orchestration method.

It is deliberately not wrapped in one large database transaction.

Execution:

1. Validate non-empty file and job type.
2. Retrieve authenticated user from SecurityContextHolder.
3. Retrieve organization and check whether it is enabled.
4. Generate fileId, jobId, eventId and correlationId.
5. Sanitize original filename.
6. Validate XLSX extension.
7. Create temporary local file.
8. Calculate SHA-256 checksum using MessageDigest.
9. Construct FileEntity with UPLOAD_INITIATED status.
10. Call transactional reserveFile().
11. Upload actual file to S3.
12. Create FileUploadedEventPayload.
13. Call transactional completeUpload().
14. Return FileUploadResponse.
15. Delete temporary file in finally.

S3 object naming convention:

```text
organizations/{organizationId}/files/{year}/{month}/{fileId}.{extension}
```

The original filename is retained separately as metadata.

### Transaction boundaries

Transaction 1:

```java
@Transactional
public void reserveFile(FileEntity fileEntity) {
    fileRepository.save(fileEntity);
}
```

Creates the initial file record with UPLOAD_INITIATED status.

Outside database transactions:

- Upload actual file to S3.

Transaction 2:

```java
@Transactional
public void completeUpload(
        UUID fileId,
        UUID jobId,
        UUID eventId,
        String correlationId,
        JobType jobType,
        FileUploadedEventPayload payload)
```

Atomically performs:

- Update existing file status to UPLOADED.
- Set uploadedAt.
- Create ProcessingJob with QUEUED status.
- Create OutboxEvent with PENDING status.

The outbox event and processing job are committed together.

The API response does not wait for Kafka.

### Failure compensation

FileUploadService uses:

```java
boolean fileReserved = false;
boolean s3UploadCompleted = false;
```

Flags become true after their respective methods return successfully.

On failure:

- Attempt to delete the S3 object if upload completed.
- Mark the file FAILED if the initial reservation succeeded.
- Add compensation errors using exception.addSuppressed().
- Always attempt to delete the temporary file.

The flag-based compensation handles ordinary exceptions but does not fully solve process crashes or ambiguous S3/database commit outcomes. A reconciliation mechanism can be added later.

## 11. Event contract

Current event record:

```java
public record FileUploadedEventPayload(
        UUID eventId,
        String eventType,
        int schemaVersion,
        UUID organizationId,
        UUID fileId,
        UUID jobId,
        String correlationId,
        String bucket,
        String objectKey,
        String originalFileName,
        long fileSize,
        String contentType,
        String checksum,
        JobType jobType,
        Instant occurredAt
) {}
```

Current upload response:

```java
public record FileUploadResponse(
        UUID fileId,
        UUID jobId,
        String correlationId,
        String originalFileName,
        FileStatus fileStatus,
        JobStatus jobStatus,
        Instant uploadedAt
) {}
```

ID responsibilities:

- fileId: Identifies the uploaded file and S3 object.
- jobId: Identifies a processing operation.
- eventId: Identifies an individual event and supports consumer idempotency.
- correlationId: Tracks the workflow across services.
- aggregateId: Identifies the business entity associated with the outbox event; currently fileId.
- claimToken: Identifies a particular publisher claim.
- publisherId: Identifies a publisher instance during its lifetime.

Actual Excel file bytes are never sent through Kafka. Only event metadata and S3 references are published.

## 12. Local Kafka infrastructure

Kafka is running successfully using Confluent Docker.

Single-node KRaft combined broker/controller mode.

```yaml
services:
  kafka-1:
    image: confluentinc/cp-kafka:latest
    container_name: healthcare-kafka

    ports:
      - "127.0.0.1:9092:9092"

    environment:
      CLUSTER_ID: "qCFGQXi-QSOQfIAbmRZM_A"
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka-1:9091

      KAFKA_LISTENERS: "INTERNAL://0.0.0.0:9090,CONTROLLER://0.0.0.0:9091,EXTERNAL://0.0.0.0:9092"

      KAFKA_ADVERTISED_LISTENERS: "INTERNAL://kafka-1:9090,EXTERNAL://${EXT_HOSTNAME:-localhost}:9092"

      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: "CONTROLLER:PLAINTEXT,EXTERNAL:PLAINTEXT,INTERNAL:PLAINTEXT"

      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_INTER_BROKER_LISTENER_NAME: INTERNAL

      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1

    volumes:
      - kafka-data:/var/lib/kafka/data

volumes:
  kafka-data:
```

Networking:

- IntelliJ applications connect to localhost:9092.
- Docker microservices connect to kafka-1:9090.
- Controller uses port 9091 inside Docker.
- API service's reported current HTTP port is 9090.
- INTERNAL port 9090 is not published to Windows.
- Eventually pin the Confluent image version instead of latest.

Topic successfully created and verified:

```text
Topic: healthcare.file-uploaded
Partitions: 3
Replication factor: 1
min.insync.replicas: 1
Leader: Broker 1
```

## 13. Kafka producer configuration

Use Spring Boot-managed dependencies:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-kafka</artifactId>
</dependency>
```

Do not manually override Spring Kafka versions without a specific compatibility reason.

Use Spring Boot auto-configured ProducerFactory and KafkaTemplate.

One ProducerFactory is sufficient for different healthcare event types because they share the same Kafka connection, reliability and JSON serialization configuration.

Latest application-local.yml configuration:

```yaml
spring:
  config:
    activate:
      on-profile: local

  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}

    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JacksonJsonSerializer
      acks: all

      properties:
        "[enable.idempotence]": true
        "[max.in.flight.requests.per.connection]": 5
        "[retry.backoff.ms]": 1000
        "[delivery.timeout.ms]": 120000
        "[request.timeout.ms]": 30000
        "[linger.ms]": 0
        "[max.block.ms]": 10000
        "[spring.json.add.type.headers]": false

app:
  kafka:
    topics:
      file-uploaded:
        name: healthcare.file-uploaded
        partitions: 3
        replicas: 1
        min-insync-replicas: 1

  outbox:
    publisher:
      enabled: true
      poll-interval-ms: 5000
      batch-size: 5
      lease-duration-seconds: 240

      max-retries: 10
      initial-backoff-seconds: 5
      max-backoff-seconds: 300

      executor:
        core-pool-size: 2
        max-pool-size: 5
        queue-capacity: 10
```

KAFKA_BOOTSTRAP_SERVERS is optional locally because the property has a default value.

Custom application properties belong under app rather than spring.kafka.

Disable Java-specific JSON type headers so that independent microservices can deserialize messages into their own DTO classes.

KafkaConfig now only declares the NewTopic bean using TopicBuilder. Spring Boot configures KafkaAdmin, ProducerFactory and KafkaTemplate.

## 14. Transactional outbox architecture

Core decisions:

- Poll PostgreSQL for eligible PENDING events.
- Claim five events per scheduled cycle.
- Use PostgreSQL FOR UPDATE SKIP LOCKED.
- Assign a unique claimToken to each claim.
- Assign a persistent lease lasting 240 seconds.
- Commit the claim transaction before publishing.
- Publish Kafka messages asynchronously.
- Process each acknowledgement independently.
- Update PostgreSQL using short independent transactions.
- Wait for the current batch's completion futures before polling again.
- Use exponential retry backoff.
- Stop automatic retry after ten recorded publishing failures.
- Protect against stale publishers using claim tokens.
- Use consumer-side idempotency to handle duplicate events.

Do not hold database transactions open while waiting for Kafka.

Do not attempt to make PostgreSQL and Kafka atomically commit using a normal @Transactional annotation.

Delivery is designed around at-least-once publishing semantics, with bounded retries and possible terminal failure requiring manual intervention. Exactly-once delivery across PostgreSQL and Kafka is not guaranteed.

## 15. OutboxEventRepository

Latest repository design:

```java
public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Query(value = """
            SELECT *
            FROM outbox_event
            WHERE status = 'PENDING'
              AND next_attempt_at <= CURRENT_TIMESTAMP
              AND (
                    locked_until IS NULL
                    OR locked_until < CURRENT_TIMESTAMP
                  )
            ORDER BY created_at
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEvent> findPendingEventsForUpdate(
            @Param("batchSize") int batchSize
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e
            FROM OutboxEvent e
            WHERE e.id = :eventId
              AND e.claimToken = :claimToken
              AND e.status = :status
            """)
    Optional<OutboxEvent> findClaimedEventForUpdate(
            @Param("eventId") UUID eventId,
            @Param("claimToken") UUID claimToken,
            @Param("status") OutboxEventStatus status
    );
}
```

The first query coordinates concurrent publishers.

The second query protects the claim-token check and subsequent status update from race conditions.

An expired lease does not automatically invalidate the claim token. The old publisher can still record its result if no other publisher has reclaimed the event.

## 16. OutboxClaimService

Latest implementation design:

```java
@Service
public class OutboxClaimService {

    private final OutboxEventRepository outboxEventRepository;

    private final String publisherId =
            UUID.randomUUID().toString();

    @Value("${app.outbox.publisher.lease-duration-seconds:240}")
    private long leaseDurationSeconds;

    public OutboxClaimService(
            OutboxEventRepository outboxEventRepository) {

        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional
    public List<OutboxEvent> claimPendingEvents(int batchSize) {

        List<OutboxEvent> events =
                outboxEventRepository
                        .findPendingEventsForUpdate(batchSize);

        Instant lockedUntil =
                Instant.now().plusSeconds(leaseDurationSeconds);

        for (OutboxEvent event : events) {
            event.setLockedUntil(lockedUntil);
            event.setLockedBy(publisherId);
            event.setClaimToken(UUID.randomUUID());
        }

        return events;
    }
}
```

Hibernate dirty checking persists changes during transaction commit.

PostgreSQL row locks are released at transaction completion.

The persisted lease prevents immediate subsequent claims.

A Testcontainers concurrency test successfully verified that two concurrent threads each claimed five different events from ten eligible records.

## 17. OutboxKafkaProducer

```java
@Service
public class OutboxKafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OutboxKafkaProducer(
            KafkaTemplate<String, Object> kafkaTemplate) {

        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, Object>> publish(
            String topic,
            String key,
            Map<String, Object> payload) {

        return kafkaTemplate.send(topic, key, payload);
    }
}
```

Kafka message key is the aggregateId converted to String.

For FILE_UPLOADED, aggregateId equals fileId.

One generic producer supports multiple future event types.

## 18. OutboxPersistenceService

Latest design uses pessimistic locking and Hibernate dirty checking rather than direct conditional UPDATE statements.

Methods:

```java
@Transactional
public boolean markPublished(
        UUID eventId,
        UUID claimToken)
```

```java
@Transactional
public boolean markPublishFailed(
        UUID eventId,
        UUID claimToken,
        String errorMessage)
```

Both methods retrieve the record using:

```java
outboxEventRepository.findClaimedEventForUpdate(
        eventId,
        claimToken,
        OutboxEventStatus.PENDING
);
```

If no matching record exists, return false without changing anything.

Successful publishing:

```java
event.setStatus(OutboxEventStatus.PUBLISHED);
event.setPublishedAt(Instant.now());
event.setLastError(null);
event.setNextAttemptAt(null);

clearLease(event);
```

Failed publishing:

```java
int retryCount = event.getRetryCount() + 1;

event.setRetryCount(retryCount);
event.setLastError(errorMessage);

if (retryCount >= maxRetries) {

    event.setStatus(OutboxEventStatus.FAILED);
    event.setNextAttemptAt(null);

} else {

    long backoffSeconds =
            calculateBackoffSeconds(retryCount);

    event.setStatus(OutboxEventStatus.PENDING);
    event.setNextAttemptAt(
            Instant.now().plusSeconds(backoffSeconds)
    );
}

clearLease(event);
```

Lease cleanup:

```java
private void clearLease(OutboxEvent event) {
    event.setLockedBy(null);
    event.setLockedUntil(null);
    event.setClaimToken(null);
}
```

Backoff calculation:

```java
private long calculateBackoffSeconds(int retryCount) {

    long delay = initialBackoffSeconds;

    for (int i = 1; i < retryCount; i++) {

        if (delay >= maxBackoffSeconds) {
            return maxBackoffSeconds;
        }

        if (delay > maxBackoffSeconds / 2) {
            return maxBackoffSeconds;
        }

        delay *= 2;
    }

    return Math.min(delay, maxBackoffSeconds);
}
```

Retry delays:

```text
Failure 1: 5 seconds
Failure 2: 10 seconds
Failure 3: 20 seconds
Failure 4: 40 seconds
Failure 5: 80 seconds
Failure 6: 160 seconds
Failure 7–9: 300 seconds
Failure 10: FAILED
```

The maxRetries property currently means maximum recorded failed attempts, including the initial attempt.

Do not reset retryCount after successful publishing because it provides useful operational history.

next_attempt_at must permit NULL for terminal statuses.

No explicit repository.save() is required for managed entities changed inside the transaction.

## 19. Scheduling and completion executor

SchedulingConfig:

```java
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
```

OutboxExecutorConfig:

```java
@Configuration
public class OutboxExecutorConfig {

    @Bean(name = "outboxCompletionExecutor")
    public ThreadPoolTaskExecutor outboxCompletionExecutor(
            @Value("${app.outbox.publisher.executor.core-pool-size:2}")
            int corePoolSize,
            @Value("${app.outbox.publisher.executor.max-pool-size:5}")
            int maxPoolSize,
            @Value("${app.outbox.publisher.executor.queue-capacity:10}")
            int queueCapacity) {

        ThreadPoolTaskExecutor executor =
                new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);

        executor.setThreadNamePrefix("outbox-completion-");

        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);

        return executor;
    }
}
```

There are three execution contexts:

- Spring scheduler thread: claims and submits events.
- Kafka producer I/O thread: handles Kafka network operations.
- Completion executor: handles result persistence.

The completion executor prevents slow PostgreSQL operations from blocking Kafka's producer I/O thread.

With five events, two core completion threads and a queue capacity of ten are sufficient for initial development.

## 20. Latest OutboxPublisherService implementation

This is the most recently proposed publisher code. Its successful execution has not yet been confirmed.

```java
@Service
@ConditionalOnProperty(
        prefix = "app.outbox.publisher",
        name = "enabled",
        havingValue = "true"
)
public class OutboxPublisherService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    OutboxPublisherService.class
            );

    private final OutboxClaimService claimService;
    private final OutboxKafkaProducer kafkaProducer;
    private final OutboxPersistenceService persistenceService;
    private final Executor completionExecutor;
    private final String fileUploadedTopic;
    private final int batchSize;

    public OutboxPublisherService(
            OutboxClaimService claimService,
            OutboxKafkaProducer kafkaProducer,
            OutboxPersistenceService persistenceService,

            @Qualifier("outboxCompletionExecutor")
            Executor completionExecutor,

            @Value("${app.kafka.topics.file-uploaded.name}")
            String fileUploadedTopic,

            @Value("${app.outbox.publisher.batch-size:5}")
            int batchSize) {

        this.claimService = claimService;
        this.kafkaProducer = kafkaProducer;
        this.persistenceService = persistenceService;
        this.completionExecutor = completionExecutor;
        this.fileUploadedTopic = fileUploadedTopic;
        this.batchSize = batchSize;

        if (batchSize < 1) {
            throw new IllegalArgumentException(
                    "Outbox batch size must be positive"
            );
        }
    }

    @Scheduled(
        fixedDelayString =
            "${app.outbox.publisher.poll-interval-ms:5000}"
    )
    public void publishPendingEvents() {

        List<OutboxEvent> events =
                claimService.claimPendingEvents(batchSize);

        if (events.isEmpty()) {
            return;
        }

        log.info(
                "Claimed {} outbox events for publishing",
                events.size()
        );

        List<CompletableFuture<Void>> futures =
                new ArrayList<>();

        for (OutboxEvent event : events) {
            futures.add(publishEvent(event));
        }

        try {

            CompletableFuture.allOf(
                    futures.toArray(
                        new CompletableFuture<?>[0]
                    )
            ).join();

        } catch (CompletionException exception) {

            log.error(
                    "One or more outbox completion operations failed",
                    exception
            );
        }
    }

    private CompletableFuture<Void> publishEvent(
            OutboxEvent event) {

        UUID eventId = event.getId();
        UUID claimToken = event.getClaimToken();

        CompletableFuture<SendResult<String, Object>>
                publishingFuture;

        try {

            String topic =
                    resolveTopic(event.getEventType());

            String key =
                    event.getAggregateId().toString();

            publishingFuture = kafkaProducer.publish(
                    topic,
                    key,
                    event.getPayload()
            );

        } catch (Exception exception) {

            publishingFuture =
                    CompletableFuture.failedFuture(exception);
        }

        return publishingFuture.handleAsync(
                (result, exception) -> {

                    try {

                        if (exception == null) {

                            handlePublishSuccess(
                                    eventId,
                                    claimToken,
                                    result
                            );

                        } else {

                            handlePublishFailure(
                                    eventId,
                                    claimToken,
                                    exception
                            );
                        }

                    } catch (
                            RuntimeException persistenceException
                    ) {

                        log.error(
                                "Failed to persist publishing result. "
                                + "eventId={}, kafkaAcknowledged={}",
                                eventId,
                                exception == null,
                                persistenceException
                        );

                        throw persistenceException;
                    }

                    return null;

                },
                completionExecutor
        );
    }

    private void handlePublishSuccess(
            UUID eventId,
            UUID claimToken,
            SendResult<String, Object> result) {

        boolean updated =
                persistenceService.markPublished(
                        eventId,
                        claimToken
                );

        if (updated) {

            RecordMetadata metadata =
                    result.getRecordMetadata();

            log.info(
                    "Outbox event published. "
                    + "eventId={}, topic={}, partition={}, offset={}",
                    eventId,
                    metadata.topic(),
                    metadata.partition(),
                    metadata.offset()
            );

        } else {

            log.warn(
                    "Kafka acknowledged event, but claim changed. "
                    + "eventId={}",
                    eventId
            );
        }
    }

    private void handlePublishFailure(
            UUID eventId,
            UUID claimToken,
            Throwable exception) {

        Throwable cause =
                unwrapException(exception);

        String errorMessage =
                cause.getClass().getSimpleName();

        boolean updated =
                persistenceService.markPublishFailed(
                        eventId,
                        claimToken,
                        errorMessage
                );

        if (updated) {

            log.warn(
                    "Outbox publishing failure recorded. "
                    + "eventId={}, errorType={}",
                    eventId,
                    errorMessage
            );

        } else {

            log.warn(
                    "Publishing failed, but claim changed. "
                    + "eventId={}",
                    eventId
            );
        }
    }

    private String resolveTopic(String eventType) {

        return switch (eventType) {

            case OutboxConstants.EVENT_FILE_UPLOADED ->
                    fileUploadedTopic;

            default -> throw new IllegalArgumentException(
                    "Unsupported outbox event type: " + eventType
            );
        };
    }

    private Throwable unwrapException(Throwable exception) {

        Throwable cause = exception;

        while ((cause instanceof CompletionException
                || cause instanceof ExecutionException)
                && cause.getCause() != null) {

            cause = cause.getCause();
        }

        return cause;
    }
}
```

Required non-project imports:

```java
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
```

### Important CompletableFuture decisions

- KafkaTemplate.send() returns a future representing Kafka delivery.
- handleAsync() registers a callback for both normal and exceptional completion.
- The callback executes on the dedicated completion executor.
- handleAsync() returns a separate CompletableFuture<Void>.
- That dependent future completes after the callback finishes.
- allOf() combines all dependent futures.
- join() waits for all result-handling operations before the scheduled method returns.
- No join() or get() is called inside the publishing loop.
- failedFuture() converts synchronous submission exceptions into exceptional futures.
- Kafka delivery failures and database persistence failures must be handled separately.

## 21. Expected end-to-end state transitions

| Stage | File | Processing job | Outbox |
|---|---|---|---|
| Initial reservation | UPLOAD_INITIATED | Absent | Absent |
| S3 upload completed, DB transaction committed | UPLOADED | QUEUED | PENDING |
| Publisher claims event | UPLOADED | QUEUED | PENDING with lease |
| Kafka acknowledges event | UPLOADED | QUEUED | PUBLISHED |
| Kafka publishing fails | UPLOADED | QUEUED | PENDING with retry timestamp |
| Retry limit reached | UPLOADED | QUEUED | FAILED |

The last three stages do not currently modify the processing job.

Future processing service lifecycle:

```text
File:
UPLOADED
  → VALIDATING
  → VALID
  → PROCESSING
  → PROCESSED
```

Alternative file outcomes:

```text
INVALID
QUARANTINED
FAILED
```

Future job lifecycle:

```text
QUEUED
  → VALIDATING
  → PROCESSING
  → COMPLETED
```

Alternative job outcomes:

```text
RETRYING
FAILED
CANCELLED
```

## 22. Testing status

### Confirmed working

- Authentication and file-upload workflow progressed successfully.
- S3 file upload and database persistence.
- PostgreSQL Flyway migrations for the current development setup.
- PostgreSQL Testcontainers.
- Concurrent outbox claiming test.
- Confluent Kafka startup.
- Kafka topic creation.
- Kafka topic metadata verified.

### Latest proposed code, pending confirmation

- OutboxPersistenceService integration tests.
- Scheduled OutboxPublisherService.
- Dedicated completion executor.
- Complete PostgreSQL-to-Kafka publishing workflow.
- Kafka outage recovery.

Do not assume these latest components have passed tests unless I explicitly confirm it.

### Existing Testcontainers approach

```java
@SpringBootTest(properties = {
    "app.outbox.publisher.enabled=false",
    "spring.kafka.admin.auto-create=false"
})
@Testcontainers
class OutboxClaimServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("healthcare_test")
                    .withUsername("test")
                    .withPassword("test");
}
```

The concurrency test inserts ten eligible events and runs two Callable tasks using ExecutorService and CountDownLatch.

Each thread claims five events.

Assertions verify ten unique IDs across both threads.

The test passed successfully.

Do not annotate the concurrent test itself with @Transactional because worker threads require independent transactions and committed test data.

## 23. Immediate next steps

First complete verification of the OutboxPublisherService.

### Manual success test

Start Kafka and run:

```powershell
docker exec -it healthcare-kafka kafka-console-consumer `
  --bootstrap-server kafka-1:9090 `
  --topic healthcare.file-uploaded `
  --from-beginning `
  --property print.key=true `
  --property print.partition=true `
  --property print.offset=true
```

Start healthcare-api-service using the local profile.

Upload a new Excel file through Postman.

Verify:

- File stored in S3.
- File record status UPLOADED.
- Job record status QUEUED.
- Outbox record status PUBLISHED.
- Kafka message contains correct event metadata.
- publishedAt populated.
- Lease fields cleared.

### Failure recovery test

1. Stop Kafka while API service is running.
2. Upload a new test file.
3. Verify API succeeds independently of Kafka.
4. Wait for Kafka publishing failure to be recorded.
5. Verify retryCount, lastError and nextAttemptAt.
6. Restart Kafka.
7. Verify automatic publishing recovery.

### Automated integration testing

Create tests using both PostgreSQL and Kafka Testcontainers.

Test:

- Successful publication.
- Kafka message content and key.
- Multiple event publishing.
- Failed publication and retry.
- Claim-token protection.
- Expired lease recovery.
- Database failure after Kafka acknowledgement.
- Duplicate delivery scenarios.

After verifying the publisher, create healthcare-file-processing-service.

## 24. Remaining project roadmap

| Step | Task | Status |
|---|---|---|
| 6 | File upload API and DB persistence | Completed |
| 7 | Outbox publisher and Kafka | Implementation/verification |
| 8 | File-processing Kafka consumer | Next |
| 9 | Antivirus, file validation and Apache POI | Pending |
| 10 | Healthcare data persistence and result publishing | Pending |
| 11 | Consume processing results and update job status | Pending |
| 12 | Report-generation microservice | Pending |
| 13 | Notification microservice | Pending |
| 14 | Quartz scheduling microservice | Pending |
| 15 | Dockerize microservices | Pending |
| 16 | Kubernetes deployment | Pending |
| 17 | Terraform and AWS deployment | Pending |
| 18 | Jenkins/GitHub Actions pipeline | Pending |
| 19 | Observability and centralized logging | Pending |

## 25. Known limitations and future improvements

- Consumer-side idempotency using eventId is mandatory.
- Producer idempotence does not eliminate application-level duplicate publishing.
- Kafka acknowledgement and PostgreSQL status update cannot be made atomic using an ordinary local transaction.
- Lease duration is a conservative timeout, not a strict guarantee.
- Automatic lease renewal is not implemented.
- Retry jitter is not implemented.
- Terminal FAILED events require manual intervention.
- Processing jobs currently remain QUEUED when outbox publication permanently fails.
- S3 upload reconciliation is not implemented.
- Strict business-event ordering across retries is not guaranteed.
- Unsupported event types currently follow the normal retry mechanism.
- Database connection, lock and statement timeouts need review.
- Executor shutdown/rejection behaviour needs testing.
- join() does not impose a separate deadline.
- File size limits and actual file-content validation must be confirmed.
- Antivirus scanning is not yet implemented.
- Healthcare business tables are not yet finalized.
- Database ownership between microservices must be explicitly designed before implementing processing-result updates.
- Real healthcare compliance is outside the demonstrated capabilities of the current personal project.

## 26. My development and learning preferences

When helping me continue:

- Follow enterprise-style engineering practices.
- Prefer constructor injection over field injection.
- Explain why a class, method, annotation or configuration is needed.
- Explain alternatives and their trade-offs.
- Do not introduce unnecessary complexity.
- Provide complete methods or classes when modifying existing code.
- Include required imports.
- Explain unfamiliar Java concepts in detail.
- Use realistic examples from this healthcare application.
- Explain thread execution and transaction boundaries explicitly.
- Explain state transitions in PostgreSQL.
- Cover both success and negative scenarios.
- When explaining CompletableFuture, callbacks or concurrency, use numbered code lines and show which thread executes each line.
- Preserve existing architectural decisions unless there is a good reason to change them.
- Do not restart the project or redesign completed components without justification.
- Use current Spring Boot 4 and Jackson 3 compatible APIs.
- Ask for my current source files when exact implementation details are important rather than inventing them.
- Keep deployment inexpensive.

Continue from the current checkpoint: verify the asynchronous OutboxPublisherService, test PostgreSQL/Kafka integration, and then implement healthcare-file-processing-service.