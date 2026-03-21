package com.badmintonclub.modules.notification.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

@Component
public class DefaultNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(DefaultNotificationSender.class);

    @Override
    public void send(NotificationMessage message) {
        log.info("Notification skipped. channel={}, recipient={}, subject={}",
                message.getChannel(), message.getRecipient(), message.getSubject());
    }
}