package com.badmintonclub.modules.maintenance.application;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.maintenance.domain.event.CourtIssueReportCreatedEvent;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class CourtIssueReportCreatedNotificationListener
    implements DomainEventListener<CourtIssueReportCreatedEvent> {

    private final NotificationSender notificationSender;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof CourtIssueReportCreatedEvent;
    }

    @Override
    public void onEvent(CourtIssueReportCreatedEvent event) {
        String severity = event.severity() == null ? "new" : event.severity().name().toLowerCase().replace('_', ' ');

        notificationSender.send(NotificationMessage.builder()
            .channel("SYSTEM")
            .recipient(String.valueOf(event.ownerUserId()))
            .type("report")
            .subject("New Court Issue Report")
            .content("A new " + severity + " issue was reported for " + event.courtName() + ".")
            .actionUrl("/owner/reports?courtId=" + event.courtId())
            .sourceEventType(event.eventType())
            .sourceAggregateId(event.aggregateId())
            .build());
    }
}
