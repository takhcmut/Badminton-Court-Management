package com.badmintonclub.modules.notification.provider;

import com.badmintonclub.modules.notification.domain.NotificationMessage;

public interface NotificationSender {
    void send(NotificationMessage message);
}