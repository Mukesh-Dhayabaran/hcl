package com.example.notificationlab;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class NotificationLabApplication {
    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(NotificationLabConfiguration.class)) {
            NotificationService service = context.getBean(NotificationService.class);

            System.out.println(service.sendEmail("student@example.com", "Spring Core email demo"));
            System.out.println(service.sendSms("+15551234567", "Spring Core SMS demo"));

            NotificationService firstServiceLookup = context.getBean(NotificationService.class);
            NotificationService secondServiceLookup = context.getBean(NotificationService.class);
            System.out.println("Singleton service identity: "
                    + System.identityHashCode(firstServiceLookup) + " == "
                    + System.identityHashCode(secondServiceLookup) + " -> "
                    + (firstServiceLookup == secondServiceLookup));

            NotificationRequest firstRequest = context.getBean(NotificationRequest.class);
            NotificationRequest secondRequest = context.getBean(NotificationRequest.class);
            System.out.println("Prototype request identity: "
                    + System.identityHashCode(firstRequest) + " != "
                    + System.identityHashCode(secondRequest) + " -> "
                    + (firstRequest != secondRequest));

            System.out.println("Notification history: " + context
                    .getBean(NotificationHistoryRepository.class).findAll());
        }
    }
}
