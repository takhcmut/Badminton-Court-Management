package com.badmintonclub.common.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EmailEvent(String to, String from, String content, UUID bookingId, OffsetDateTime occurredAt) implements DomainEvent{
    @Override
    public String eventType(){
        return "EMAIL_EVENT";
    }
    @Override
    public UUID aggregateId(){
        return bookingId;
    }
}
