package com.example.notificationlab;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class EmailNotificationSender implements NotificationSender {
    @Override
    public String send(String recipient, String message) {
        return "Email to " + recipient + ": " + message;
    }
}
