package com.hcl.assignment10.notification;

import com.hcl.assignment10.model.User;

public final class ConsoleEmailSender implements EmailSender {
    @Override
    public void sendRegistrationEmail(User user) {
        System.out.printf("Registration email sent to %s%n", user.email());
    }
}
