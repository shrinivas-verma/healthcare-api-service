package com.shrinivas.healthcare_api_service.repository;

import com.shrinivas.healthcare_api_service.enums.OutboxEventStatus;
import com.shrinivas.healthcare_api_service.model.OutboxEvent;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


@Repository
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

