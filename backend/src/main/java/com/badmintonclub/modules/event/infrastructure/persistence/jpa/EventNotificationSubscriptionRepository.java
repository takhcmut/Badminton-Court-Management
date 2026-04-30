package com.badmintonclub.modules.event.infrastructure.persistence.jpa;

import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventNotificationSubscriptionEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventNotificationSubscriptionRepository
        extends JpaRepository<EventNotificationSubscriptionEntity, UUID> {

    @EntityGraph(attributePaths = {"event", "user"})
    Optional<EventNotificationSubscriptionEntity> findByEventIdAndUserId(UUID eventId, UUID userId);

    void deleteByEventIdAndUserId(UUID eventId, UUID userId);

    @EntityGraph(attributePaths = {"event", "user"})
    List<EventNotificationSubscriptionEntity> findByEventIdAndSubscribedTrueAndEventChangesTrue(UUID eventId);

    @EntityGraph(attributePaths = {"event", "user"})
    List<EventNotificationSubscriptionEntity> findByEventIdAndSubscribedTrueAndSlotAvailableTrue(UUID eventId);

    @EntityGraph(attributePaths = {"event", "user"})
    List<EventNotificationSubscriptionEntity>
    findBySubscribedTrueAndOneDayBeforeTrueAndEvent_StartDatetimeBetween(
            OffsetDateTime from,
            OffsetDateTime to
    );

    @EntityGraph(attributePaths = {"event", "user"})
    List<EventNotificationSubscriptionEntity>
    findBySubscribedTrueAndOneHourBeforeTrueAndEvent_StartDatetimeBetween(
            OffsetDateTime from,
            OffsetDateTime to
    );
}
