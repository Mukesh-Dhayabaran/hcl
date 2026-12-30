package com.hcl.assignment10.notification.sms;

public interface LegacySmsGateway {
    void deliverTextMessage(String mobileNumber, String textContent);
}
