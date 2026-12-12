package com.example.notificationlab;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationSender emailSender;
    private final NotificationSender smsSender;
    private final NotificationHistoryRepository repository;
    private boolean initialized;
    private boolean destroyed;

    public NotificationService(
            NotificationSender emailSender,
            @Qualifier("smsNotificationSender") NotificationSender smsSender,
            NotificationHistoryRepository repository) {
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.repository = repository;
    }

    public String sendEmail(String recipient, String message) {
        return sendAndRecord(emailSender, recipient, message);
    }

    public String sendSms(String recipient, String message) {
        return sendAndRecord(smsSender, recipient, message);
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    @PostConstruct
    void initialize() {
        initialized = true;
        System.out.println("NotificationService initialized");
    }

    @PreDestroy
    void destroy() {
        destroyed = true;
        System.out.println("NotificationService destroyed");
    }

    private String sendAndRecord(NotificationSender sender, String recipient, String message) {
        String notification = sender.send(recipient, message);
        repository.save(notification);
        return notification;
    }
}
