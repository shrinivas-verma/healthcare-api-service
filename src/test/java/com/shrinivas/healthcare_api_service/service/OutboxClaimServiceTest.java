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
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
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

    @Autowired
    private OutboxClaimService claimService;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    private final List<UUID> testEventIds = new ArrayList<>();


    @BeforeEach
    void setup() {

        for (int i = 0; i < 10; i++) {

            OutboxEvent event = new OutboxEvent();

            UUID eventId = UUID.randomUUID();

            event.setId(eventId);
            event.setAggregateType(OutboxConstants.AGGREGATE_FILE);
            event.setAggregateId(UUID.randomUUID());
            event.setEventType(OutboxConstants.EVENT_FILE_UPLOADED);

            event.setPayload(Map.of(
                    "test", true,
                    "testEventNumber", i
            ));

            event.setStatus(OutboxEventStatus.PENDING);
            event.setRetryCount(0);

            event.setPublishedAt(null);
            event.setLastError(null);

            event.setNextAttemptAt(
                    Instant.now().minusSeconds(60)
            );

            event.setLockedBy(null);
            event.setLockedUntil(null);
            event.setClaimToken(null);

            outboxEventRepository.save(event);

            testEventIds.add(eventId);
        }

        outboxEventRepository.flush();
    }

    @AfterEach
    void cleanup() {

        outboxEventRepository.deleteAllById(testEventIds);

        outboxEventRepository.flush();

        testEventIds.clear();
    }


    @Test
    void twoPublishersShouldNotClaimSameEvents() throws Exception {

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Callable<List<UUID>> publisherA = () -> {

            ready.countDown();
            start.await();

            List<OutboxEvent> events =
                    claimService.claimPendingEvents(5);

            List<UUID> ids = new ArrayList<>();

            for (OutboxEvent event : events) {
                ids.add(event.getId());
            }

            return ids;
        };

        Callable<List<UUID>> publisherB = () -> {

            ready.countDown();
            start.await();

            List<OutboxEvent> events =
                    claimService.claimPendingEvents(5);

            List<UUID> ids = new ArrayList<>();

            for (OutboxEvent event : events) {
                ids.add(event.getId());
            }

            return ids;
        };

        try {
            Future<List<UUID>> futureA =
                    executor.submit(publisherA);

            Future<List<UUID>> futureB =
                    executor.submit(publisherB);

            // Wait until both threads are ready.
            assertTrue(ready.await(5, TimeUnit.SECONDS));

            // Release both threads together.
            start.countDown();

            List<UUID> idsA = futureA.get();
            List<UUID> idsB = futureB.get();

            assertEquals(5, idsA.size());
            assertEquals(5, idsB.size());

            // Verify that both publishers received different events.
            Set<UUID> uniqueIds = new HashSet<>(idsA);
            uniqueIds.addAll(idsB);

            assertEquals(10, uniqueIds.size());

        } finally {
            executor.shutdownNow();
        }
    }
}
