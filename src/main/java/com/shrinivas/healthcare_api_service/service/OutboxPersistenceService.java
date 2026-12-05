package com.shrinivas.healthcare_api_service.service;

import com.shrinivas.healthcare_api_service.enums.OutboxEventStatus;
import com.shrinivas.healthcare_api_service.model.OutboxEvent;
import com.shrinivas.healthcare_api_service.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;


@Service
public class OutboxPersistenceService {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPersistenceService.class);

    private final OutboxEventRepository outboxEventRepository;

    private final int maxRetries;
    private final long initialBackoffSeconds;
    private final long maxBackoffSeconds;

    public OutboxPersistenceService(
            OutboxEventRepository outboxEventRepository,

            @Value("${app.outbox.publisher.max-retries:10}")
            int maxRetries,

            @Value("${app.outbox.publisher.initial-backoff-seconds:5}")
            long initialBackoffSeconds,

            @Value("${app.outbox.publisher.max-backoff-seconds:300}")
            long maxBackoffSeconds) {

        this.outboxEventRepository = outboxEventRepository;
        this.maxRetries = maxRetries;
        this.initialBackoffSeconds = initialBackoffSeconds;
        this.maxBackoffSeconds = maxBackoffSeconds;

        if (maxRetries < 1
                || initialBackoffSeconds < 1
                || maxBackoffSeconds < initialBackoffSeconds) {

            throw new IllegalArgumentException(
                    "Invalid outbox retry configuration"
            );
        }
    }

    @Transactional
    public boolean markPublished(
            UUID eventId,
            UUID claimToken) {

        Optional<OutboxEvent> optionalEvent =
                outboxEventRepository.findClaimedEventForUpdate(
                        eventId,
                        claimToken,
                        OutboxEventStatus.PENDING
                );

        if (optionalEvent.isEmpty()) {
            log.warn(
                    "Cannot mark event as published. " + "Claim no longer valid. eventId={}",
                    eventId);
            return false;
        }

        OutboxEvent event = optionalEvent.get();

        event.setStatus(OutboxEventStatus.PUBLISHED);
        event.setPublishedAt(Instant.now());
        event.setLastError(null);
        event.setNextAttemptAt(null);

        clearLease(event);

        return true;
    }

    @Transactional
    public boolean markPublishFailed(
            UUID eventId,
            UUID claimToken,
            String errorMessage) {

        Optional<OutboxEvent> optionalEvent =
                outboxEventRepository.findClaimedEventForUpdate(
                        eventId,
                        claimToken,
                        OutboxEventStatus.PENDING
                );

        if (optionalEvent.isEmpty()) {
            log.warn("Cannot record publishing failure. " + "Claim no longer valid. eventId={}",
                    eventId);
            return false;
        }

        OutboxEvent event = optionalEvent.get();

        int retryCount = event.getRetryCount() + 1;

        event.setRetryCount(retryCount);
        event.setLastError(errorMessage);

        if (retryCount >= maxRetries) {
            event.setStatus(OutboxEventStatus.FAILED);
            event.setNextAttemptAt(null);
        } else {
            long backoffSeconds = calculateBackoffSeconds(retryCount);
            event.setStatus(OutboxEventStatus.PENDING);
            event.setNextAttemptAt(Instant.now().plusSeconds(backoffSeconds));
        }

        clearLease(event);

        return true;
    }

    private long calculateBackoffSeconds(int retryCount) {

        long delay = initialBackoffSeconds;

        for (int i = 1; i < retryCount; i++) {

            if (delay >= maxBackoffSeconds) {
                return maxBackoffSeconds;
            }

            if (delay > maxBackoffSeconds / 2) {
                return maxBackoffSeconds;
            }

            delay = delay * 2;
        }

        return Math.min(delay, maxBackoffSeconds);
    }

    private void clearLease(OutboxEvent event) {

        event.setLockedBy(null);
        event.setLockedUntil(null);
        event.setClaimToken(null);
    }
}
