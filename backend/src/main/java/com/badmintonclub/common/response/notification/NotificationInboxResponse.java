package com.badmintonclub.common.response.notification;

import java.util.List;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationInboxResponse {
    private long unreadCount;
    private List<NotificationItemResponse> items;
}
