package com.badmintonclub.modules.booking.application;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteRequestedEvent;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingInviteRequestedNotificationListener implements DomainEventListener<BookingInviteRequestedEvent> {

    private final NotificationSender notificationSender;
    private final BookingInviteRepository bookingInviteRepository;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof BookingInviteRequestedEvent;
    }

    @Override
    public void onEvent(BookingInviteRequestedEvent event) {
        BookingInviteEntity invite = bookingInviteRepository.findById(event.inviteId()).orElse(null);
        if (invite == null) {
            return;
        }

        boolean isPublicJoin = invite.getSource() == BookingParticipantSource.PUBLIC_JOIN;
        String recipient = isPublicJoin
                ? String.valueOf(event.invitedByUserId())
                : String.valueOf(event.invitedUserId());
        String subject = isPublicJoin ? "New join request" : "Booking invitation";
        String content = isPublicJoin
                ? "A player requested to join booking item " + event.bookingItemId() + "."
                : "You have been invited to join booking item " + event.bookingItemId() + ".";

        notificationSender.send(NotificationMessage.builder()
                .channel("SYSTEM")
                .recipient(recipient)
                .type(isPublicJoin ? "social" : "booking")
                .subject(subject)
                .content(content)
                .actionUrl(isPublicJoin ? "/booking-session/" + event.bookingItemId() : "/my-bookings")
                .sourceEventType(event.eventType())
                .sourceAggregateId(event.aggregateId())
                .build());
    }
}
