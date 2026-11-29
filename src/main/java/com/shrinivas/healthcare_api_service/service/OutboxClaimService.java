package com.shrinivas.healthcare_api_service.service;

import com.shrinivas.healthcare_api_service.model.OutboxEvent;
import com.shrinivas.healthcare_api_service.repository.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxClaimService {
    private final OutboxEventRepository outboxEventRepository;
    private final String publisherId = UUID.randomUUID().toString();

    @Value("${app.outbox.publisher.lease-duration-seconds:180}")
    private long leaseDurationSeconds;

    public OutboxClaimService(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional
    public List<OutboxEvent> claimPendingEvents(int batchSize){
        List<OutboxEvent> events= outboxEventRepository.findPendingEventsForUpdate(batchSize);
        Instant lockedUntil=Instant.now().plusSeconds(leaseDurationSeconds);
        for(OutboxEvent event:events){
            event.setLockedUntil(lockedUntil);
            event.setLockedBy(publisherId);
            event.setClaimToken(UUID.randomUUID());
        }
        return events;
    }

}
