package com.badmintonclub.modules.booking.application;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.booking.domain.dto.BookingItemStatusChangedEvent;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingItemStatusChangedNotificationListener implements DomainEventListener<BookingItemStatusChangedEvent> {

    private static final DateTimeFormatter NOTIFICATION_DATE =
        DateTimeFormatter.ofPattern("MMM d, yyyy 'at' HH:mm").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final BookingItemRepository bookingItemRepository;
    private final NotificationSender notificationSender;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof BookingItemStatusChangedEvent;
    }

    @Override
    public void onEvent(BookingItemStatusChangedEvent event) {
        if (event.newValue() != BookingStatus.CONFIRMED) {
            return;
        }

        BookingItemEntity item = bookingItemRepository.findByIdWithNotificationContext(event.itemId()).orElse(null);
        if (item == null || item.getBookingOrder() == null || item.getBookingOrder().getBookedByUser() == null) {
            return;
        }

        notificationSender.send(NotificationMessage.builder()
            .channel("SYSTEM")
            .recipient(String.valueOf(item.getBookingOrder().getBookedByUser().getId()))
            .type("booking")
            .subject("Booking Confirmed")
            .content(
                "Your booking at " + item.getCourt().getName() +
                " for " + NOTIFICATION_DATE.format(item.getStartTime()) +
                " has been confirmed."
            )
            .actionUrl("/my-bookings")
            .sourceEventType(event.eventType())
            .sourceAggregateId(event.aggregateId())
            .build());
    }
}
