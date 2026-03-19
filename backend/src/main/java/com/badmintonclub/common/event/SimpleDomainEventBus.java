package com.badmintonclub.common.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class SimpleDomainEventBus implements DomainEventBus {

    // only read
    private final List<DomainEventListener<?>> listeners = new CopyOnWriteArrayList<>();

    public SimpleDomainEventBus(List<DomainEventListener<?>> discoveredListeners) {
        this.listeners.addAll(discoveredListeners);
    }

    @Override
    public void publish(DomainEvent event) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatch(event);
                }
            });
            return;
        }
        dispatch(event);
    }
    
    @SuppressWarnings("unchecked")
    private <T extends DomainEvent> void dispatch(T event) {
        for (DomainEventListener<?> listener : listeners) {
            if (listener.supports(event)) {
                ((DomainEventListener<T>) listener).onEvent(event);
            }
        }
    }
}