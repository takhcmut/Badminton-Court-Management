package com.badmintonclub.modules.booking.application;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteAcceptedEvent;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingInviteAcceptedNotificationListener implements DomainEventListener<BookingInviteAcceptedEvent> {

    private final BookingInviteRepository bookingInviteRepository;
    private final NotificationSender notificationSender;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof BookingInviteAcceptedEvent;
    }

    @Override
    public void onEvent(BookingInviteAcceptedEvent event) {
        BookingInviteEntity invite = bookingInviteRepository.findNotificationViewById(event.inviteId()).orElse(null);
        if (invite == null || invite.getInvitedByUser() == null || invite.getInvitedUser() == null) {
            return;
        }

        String playerName = invite.getInvitedUser().getFullName();
        if (playerName == null || playerName.trim().isEmpty()) {
            playerName = invite.getInvitedUser().getEmail();
        }
        if (playerName == null || playerName.trim().isEmpty()) {
            playerName = "A player";
        }

        notificationSender.send(NotificationMessage.builder()
            .channel("SYSTEM")
            .recipient(String.valueOf(invite.getInvitedByUser().getId()))
            .type("social")
            .subject("New Player Joined")
            .content(playerName + " joined your session at " + invite.getBookingItem().getCourt().getName() + ".")
            .actionUrl("/booking-session/" + invite.getBookingItem().getId())
            .sourceEventType(event.eventType())
            .sourceAggregateId(event.aggregateId())
            .build());
    }
}
