package com.badmintonclub.modules.event.infrastructure.persistence.jpa;

import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventNotificationSubscriptionEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EventNotificationSubscriptionRepository
        extends JpaRepository<EventNotificationSubscriptionEntity, UUID> {

    @EntityGraph(attributePaths = {"event", "user"})
    Optional<EventNotificationSubscriptionEntity> findByEventIdAndUserId(UUID eventId, UUID userId);

    void deleteByEventIdAndUserId(UUID eventId, UUID userId);
}
