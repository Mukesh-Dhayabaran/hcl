package com.example.notificationlab;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Repository;

@Repository
public class NotificationHistoryRepository {
    private final List<String> notifications = new ArrayList<>();

    public void save(String notification) {
        notifications.add(notification);
    }

    public List<String> findAll() {
        return List.copyOf(notifications);
    }
}
