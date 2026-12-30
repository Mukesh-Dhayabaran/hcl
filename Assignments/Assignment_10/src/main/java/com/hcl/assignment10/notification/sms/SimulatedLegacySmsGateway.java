package com.hcl.assignment10.notification.sms;

public final class SimulatedLegacySmsGateway implements LegacySmsGateway {
    @Override
    public void deliverTextMessage(String mobileNumber, String textContent) {
        System.out.printf("Simulated legacy SMS to %s: %s%n", mobileNumber, textContent);
    }
}
