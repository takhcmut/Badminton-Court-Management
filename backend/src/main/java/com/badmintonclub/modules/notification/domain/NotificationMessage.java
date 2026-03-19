package com.badmintonclub.modules.notification.domain;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class NotificationMessage {
    String channel;
    String recipient;
    String subject;
    String content;
}