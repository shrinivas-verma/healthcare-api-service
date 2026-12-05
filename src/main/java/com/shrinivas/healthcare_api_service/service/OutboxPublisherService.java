package com.shrinivas.healthcare_api_service.service;


import com.shrinivas.healthcare_api_service.constant.OutboxConstants;
import com.shrinivas.healthcare_api_service.model.OutboxEvent;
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

@Service
@ConditionalOnProperty(
        prefix = "app.outbox.publisher",
        name = "enabled",
        havingValue = "true"
)
public class OutboxPublisherService {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherService.class);

    private final OutboxClaimService claimService;

    private final OutboxKafkaProducerService kafkaProducer;

    private final OutboxPersistenceService persistenceService;

    private final Executor completionExecutor;

    private final String fileUploadedTopic;

    private final int batchSize;

    public OutboxPublisherService(
            OutboxClaimService claimService, OutboxKafkaProducerService kafkaProducer,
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
            throw new IllegalArgumentException("Outbox batch size must be positive");
        }
    }

    @Scheduled(fixedDelayString = "${app.outbox.publisher.poll-interval-ms:5000}")
    public void publishPendingEvents() {

        List<OutboxEvent> events = claimService.claimPendingEvents(batchSize);

        if (events.isEmpty()) {
            return;
        }

        log.info("Claimed {} outbox events for publishing", events.size());

        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (OutboxEvent event : events) {
            CompletableFuture<Void> future = publishEvent(event);
            futures.add(future);
        }

        try {
            CompletableFuture<?>[] futureArray = futures.toArray(new CompletableFuture<?>[0]);
            CompletableFuture<Void> combinedFuture = CompletableFuture.allOf(futureArray);
            combinedFuture.join();

        } catch (CompletionException exception) {
            log.error("One or more outbox completion operations failed", exception);
        }
    }

    private CompletableFuture<Void> publishEvent(OutboxEvent event) {

        UUID eventId = event.getId();
        UUID claimToken = event.getClaimToken();

        CompletableFuture<SendResult<String, Object>> publishingFuture;

        try {
            String topic = resolveTopic(event.getEventType());
            String key = event.getAggregateId().toString();
            publishingFuture = kafkaProducer.publish(topic, key, event.getPayload());
        } catch (Exception exception) {
            publishingFuture = CompletableFuture.failedFuture(exception);
        }

        return publishingFuture.handleAsync((result, exception) -> {
            try {
                if (exception == null) {
                    handlePublishSuccess(eventId, claimToken, result);
                } else {
                    handlePublishFailure(eventId, claimToken, exception);
                }
            } catch (RuntimeException persistenceException) {
                log.error("Failed to persist publishing result. " + "eventId={}, kafkaAcknowledged={}",
                        eventId,
                        exception == null,
                        persistenceException);
                throw persistenceException;
            }

            return null;
            }, completionExecutor
        );

    }

    private void handlePublishSuccess(
            UUID eventId,
            UUID claimToken,
            SendResult<String, Object> result) {

        boolean updated = persistenceService.markPublished(eventId, claimToken);

        if (updated) {
            RecordMetadata metadata = result.getRecordMetadata();
            log.info(
                    "Outbox event published. " + "eventId={}, topic={}, partition={}, offset={}",
                    eventId,
                    metadata.topic(),
                    metadata.partition(),
                    metadata.offset());
        } else {
            log.warn("Kafka acknowledged event, but claim changed. " + "eventId={}", eventId);
        }
    }

    private void handlePublishFailure(UUID eventId, UUID claimToken, Throwable exception) {
        Throwable cause = unwrapException(exception);
        String errorMessage = cause.getClass().getSimpleName();

        boolean updated = persistenceService.markPublishFailed(eventId, claimToken, errorMessage);

        if (updated) {
            log.warn("Outbox publishing failure recorded. " + "eventId={}, errorType={}", eventId, errorMessage);
        } else {
            log.warn("Publishing failed, but claim changed. eventId={}", eventId);
        }
    }

    private String resolveTopic(String eventType) {
        return switch (eventType) {
            case OutboxConstants.EVENT_FILE_UPLOADED -> fileUploadedTopic;
            default -> throw new IllegalArgumentException(
                    "Unsupported outbox event type: " + eventType
            );
        };
    }

    private Throwable unwrapException(Throwable exception) {
        Throwable cause = exception;
        while (
                (cause instanceof CompletionException || cause instanceof ExecutionException)
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }
}
