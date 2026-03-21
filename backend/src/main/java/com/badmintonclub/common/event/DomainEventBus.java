package com.badmintonclub.common.event;

public interface DomainEventBus {
    void publish(DomainEvent event);
}