package com.badmintonclub.modules.booking.application;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.booking.domain.dto.BookingOrderCreatedEvent;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingOrderCreatedNotificationListener implements DomainEventListener<BookingOrderCreatedEvent> {

    private final NotificationSender notificationSender;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof BookingOrderCreatedEvent;
    }

    @Override
    public void onEvent(BookingOrderCreatedEvent event) {
        notificationSender.send(NotificationMessage.builder()
                .channel("SYSTEM")
                .recipient(String.valueOf(event.bookedByUserId()))
                .type("booking")
                .subject("Booking created")
                .content("Booking order " + event.bookingOrderId() + " was created successfully.")
                .actionUrl("/my-bookings")
                .sourceEventType(event.eventType())
                .sourceAggregateId(event.aggregateId())
                .build());
    }
}
