package com.badmintonclub.modules.notification.domain;

import java.util.UUID;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class NotificationMessage {
    String channel;
    String recipient;
    String subject;
    String content;
    String type;
    String actionUrl;
    String sourceEventType;
    UUID sourceAggregateId;
}
