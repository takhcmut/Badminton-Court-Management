package com.badmintonclub.common.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface DomainEvent {
    String eventType();
    UUID aggregateId();
    OffsetDateTime occurredAt();
}