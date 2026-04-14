package com.badmintonclub.modules.club.application;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.club.domain.event.ClubJoinRequestApprovedEvent;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ClubJoinRequestApprovedNotificationListener
    implements DomainEventListener<ClubJoinRequestApprovedEvent> {

    private final NotificationSender notificationSender;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof ClubJoinRequestApprovedEvent;
    }

    @Override
    public void onEvent(ClubJoinRequestApprovedEvent event) {
        notificationSender.send(NotificationMessage.builder()
            .channel("SYSTEM")
            .recipient(String.valueOf(event.requesterUserId()))
            .type("club")
            .subject("Join Request Approved")
            .content("Your request to join " + event.clubName() + " has been approved.")
            .actionUrl("/clubs/" + event.clubId())
            .sourceEventType(event.eventType())
            .sourceAggregateId(event.aggregateId())
            .build());
    }
}
