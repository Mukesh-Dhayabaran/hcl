package com.hcl.assignment10.notification;

import com.hcl.assignment10.notification.sms.LegacySmsGateway;
import com.hcl.assignment10.notification.sms.LegacySmsGatewayAdapter;

import java.util.Objects;

public final class NotificationSenderFactory {
    private final LegacySmsGateway legacySmsGateway;

    public NotificationSenderFactory(LegacySmsGateway legacySmsGateway) {
        this.legacySmsGateway = Objects.requireNonNull(legacySmsGateway, "legacySmsGateway");
    }

    public NotificationSender create(NotificationType type) {
        Objects.requireNonNull(type, "type");
        return switch (type) {
            case EMAIL -> new EmailNotificationSender();
            case SMS -> new LegacySmsGatewayAdapter(legacySmsGateway);
        };
    }
}
