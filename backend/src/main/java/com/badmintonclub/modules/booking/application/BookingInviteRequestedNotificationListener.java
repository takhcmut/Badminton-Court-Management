package com.badmintonclub.modules.booking.application;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteRequestedEvent;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingInviteRequestedNotificationListener implements DomainEventListener<BookingInviteRequestedEvent> {

    private final NotificationSender notificationSender;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof BookingInviteRequestedEvent;
    }

    @Override
    public void onEvent(BookingInviteRequestedEvent event) {
        notificationSender.send(NotificationMessage.builder()
                .channel("SYSTEM")
                .recipient(String.valueOf(event.invitedUserId()))
                .subject("Booking invitation pending approval")
                .content("Your invitation for booking order " + event.bookingOrderId() + " is pending approval.")
                .build());
    }
}