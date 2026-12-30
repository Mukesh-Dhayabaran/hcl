package com.hcl.assignment10.notification.sms;

import com.hcl.assignment10.notification.NotificationSender;

import java.util.Objects;

public final class LegacySmsGatewayAdapter implements NotificationSender {
    private final LegacySmsGateway gateway;

    public LegacySmsGatewayAdapter(LegacySmsGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    @Override
    public void send(String recipient, String message) {
        gateway.deliverTextMessage(recipient, message);
    }
}
