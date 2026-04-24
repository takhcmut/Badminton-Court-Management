package com.badmintonclub.modules.event.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.event.domain.model.EventRegistrationStatus;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventRegistrationEntity;

public interface EventRegistrationRepository extends JpaRepository<EventRegistrationEntity, UUID> {

    long countByEvent_IdAndStatus(UUID eventId, EventRegistrationStatus status);

    Optional<EventRegistrationEntity> findByEvent_IdAndUser_IdAndStatus(
            UUID eventId,
            UUID userId,
            EventRegistrationStatus status
    );

    @EntityGraph(attributePaths = {"user"})
    List<EventRegistrationEntity> findAllByEvent_IdAndStatusOrderByRegisteredAtAsc(
            UUID eventId,
            EventRegistrationStatus status
    );

    @Query("""
        select count(r)
        from EventRegistrationEntity r
        where r.event.id = :eventId
          and r.status = com.badmintonclub.modules.event.domain.model.EventRegistrationStatus.CANCELLED
    """)
    long countCancelledByEventId(@Param("eventId") UUID eventId);

    long countByUser_IdAndStatus(UUID userId, EventRegistrationStatus status);
}
