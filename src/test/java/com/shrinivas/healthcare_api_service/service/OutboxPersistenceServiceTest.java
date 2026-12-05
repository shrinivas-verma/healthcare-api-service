package com.shrinivas.healthcare_api_service.service;

import com.shrinivas.healthcare_api_service.constant.OutboxConstants;
import com.shrinivas.healthcare_api_service.enums.OutboxEventStatus;
import com.shrinivas.healthcare_api_service.model.OutboxEvent;
import com.shrinivas.healthcare_api_service.repository.OutboxEventRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "app.outbox.publisher.enabled=false",
        "app.outbox.publisher.max-retries=10",
        "app.outbox.publisher.initial-backoff-seconds=5",
        "app.outbox.publisher.max-backoff-seconds=300",
        "spring.kafka.admin.auto-create=false"
})
@Testcontainers
class OutboxPersistenceServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("healthcare_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private OutboxPersistenceService persistenceService;

    @Autowired
    private OutboxClaimService claimService;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private UUID eventId;
    private UUID claimToken;

    @BeforeEach
    void setup() {

        OutboxEvent event = new OutboxEvent();

        eventId = UUID.randomUUID();

        event.setId(eventId);
        event.setAggregateType(OutboxConstants.AGGREGATE_FILE);
        event.setAggregateId(UUID.randomUUID());
        event.setEventType(OutboxConstants.EVENT_FILE_UPLOADED);

        event.setPayload(Map.of("test", true));

        event.setStatus(OutboxEventStatus.PENDING);
        event.setRetryCount(0);

        event.setNextAttemptAt(
                Instant.now().minusSeconds(60)
        );

        outboxEventRepository.saveAndFlush(event);

        List<OutboxEvent> claimedEvents =
                claimService.claimPendingEvents(1);

        assertEquals(1, claimedEvents.size());

        OutboxEvent claimedEvent = claimedEvents.getFirst();

        assertEquals(eventId, claimedEvent.getId());
        assertNotNull(claimedEvent.getClaimToken());

        claimToken = claimedEvent.getClaimToken();
    }

    @AfterEach
    void cleanup() {

        if (eventId != null) {
            outboxEventRepository.deleteAllById(
                    List.of(eventId)
            );
        }
    }

    @Test
    void shouldMarkEventAsPublished() {

        boolean updated = persistenceService.markPublished(
                eventId,
                claimToken
        );

        assertTrue(updated);

        OutboxEvent event = outboxEventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                OutboxEventStatus.PUBLISHED,
                event.getStatus()
        );

        assertNotNull(event.getPublishedAt());

        assertNull(event.getLastError());
        assertNull(event.getNextAttemptAt());

        assertNull(event.getLockedBy());
        assertNull(event.getLockedUntil());
        assertNull(event.getClaimToken());

        assertEquals(0, event.getRetryCount());
    }

    @Test
    void shouldScheduleRetryAfterPublishingFailure() {

        Instant beforeFailure = Instant.now();

        boolean updated = persistenceService.markPublishFailed(
                eventId,
                claimToken,
                "Kafka delivery timeout"
        );

        Instant afterFailure = Instant.now();

        assertTrue(updated);

        OutboxEvent event = outboxEventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                OutboxEventStatus.PENDING,
                event.getStatus()
        );

        assertEquals(1, event.getRetryCount());

        assertEquals(
                "Kafka delivery timeout",
                event.getLastError()
        );

        assertNotNull(event.getNextAttemptAt());

        assertFalse(
                event.getNextAttemptAt().isBefore(
                        beforeFailure.plusSeconds(5)
                                .minusMillis(1)
                )
        );

        assertFalse(
                event.getNextAttemptAt().isAfter(
                        afterFailure.plusSeconds(5)
                                .plusMillis(1)
                )
        );

        assertNull(event.getPublishedAt());

        assertNull(event.getLockedBy());
        assertNull(event.getLockedUntil());
        assertNull(event.getClaimToken());
    }

    @Test
    void shouldMarkEventAsFailedAfterMaximumRetries() {

        OutboxEvent event = outboxEventRepository
                .findById(eventId)
                .orElseThrow();

        event.setRetryCount(9);

        outboxEventRepository.saveAndFlush(event);

        boolean updated = persistenceService.markPublishFailed(
                eventId,
                claimToken,
                "Kafka unavailable"
        );

        assertTrue(updated);

        OutboxEvent failedEvent = outboxEventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                OutboxEventStatus.FAILED,
                failedEvent.getStatus()
        );

        assertEquals(10, failedEvent.getRetryCount());

        assertEquals(
                "Kafka unavailable",
                failedEvent.getLastError()
        );

        assertNull(failedEvent.getNextAttemptAt());
        assertNull(failedEvent.getPublishedAt());

        assertNull(failedEvent.getLockedBy());
        assertNull(failedEvent.getLockedUntil());
        assertNull(failedEvent.getClaimToken());
    }

    @Test
    void shouldRejectPublishingResultWithInvalidClaimToken() {

        UUID invalidToken = UUID.randomUUID();

        boolean updated = persistenceService.markPublished(
                eventId,
                invalidToken
        );

        assertFalse(updated);

        OutboxEvent event = outboxEventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                OutboxEventStatus.PENDING,
                event.getStatus()
        );

        assertEquals(claimToken, event.getClaimToken());

        assertNotNull(event.getLockedBy());
        assertNotNull(event.getLockedUntil());

        assertNull(event.getPublishedAt());
        assertEquals(0, event.getRetryCount());
    }
}
