package com.hcl.assignment10.notification;

import com.hcl.assignment10.model.User;

public interface EmailSender {
    void sendRegistrationEmail(User user);
}
