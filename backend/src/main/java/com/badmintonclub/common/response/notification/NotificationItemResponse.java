package com.badmintonclub.common.response.notification;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationItemResponse {
    private UUID id;
    private String type;
    private String title;
    private String message;
    private String actionUrl;
    private boolean read;
    private OffsetDateTime createdAt;
    private OffsetDateTime readAt;
}
