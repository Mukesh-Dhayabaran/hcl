package com.example.notificationlab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class NotificationLabApplicationTest {
    private AnnotationConfigApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(NotificationLabConfiguration.class);
    }

    @AfterEach
    void tearDown() {
        if (context.isActive()) {
            context.close();
        }
    }

    @Test
    void primaryAndQualifiedSendersAreResolvedAndBothSend() {
        EmailNotificationSender emailSender = context.getBean(EmailNotificationSender.class);
        SmsNotificationSender smsSender = context.getBean(SmsNotificationSender.class);
        NotificationService service = context.getBean(NotificationService.class);

        assertSame(emailSender, context.getBean(NotificationSender.class));
        assertEquals("Email to student@example.com: Hello by email",
                service.sendEmail("student@example.com", "Hello by email"));
        assertEquals("SMS to +15551234567: Hello by SMS",
                service.sendSms("+15551234567", "Hello by SMS"));
        assertEquals(2, context.getBean(NotificationHistoryRepository.class).findAll().size());
        assertNotSame(emailSender, smsSender);
    }

    @Test
    void senderImplementationsFormatTheirNotifications() {
        assertEquals("Email to person@example.com: Welcome",
                context.getBean(EmailNotificationSender.class).send("person@example.com", "Welcome"));
        assertEquals("SMS to +15550001111: Welcome",
                context.getBean(SmsNotificationSender.class).send("+15550001111", "Welcome"));
    }

    @Test
    void singletonAndPrototypeScopesHaveExpectedIdentities() {
        NotificationService firstService = context.getBean(NotificationService.class);
        NotificationService secondService = context.getBean(NotificationService.class);
        NotificationRequest firstRequest = context.getBean(NotificationRequest.class);
        NotificationRequest secondRequest = context.getBean(NotificationRequest.class);

        assertSame(firstService, secondService);
        assertNotSame(firstRequest, secondRequest);
    }

    @Test
    void singletonLifecycleCallbacksRunWhenContextCloses() {
        NotificationService service = context.getBean(NotificationService.class);
        assertTrue(service.isInitialized());
        assertFalse(service.isDestroyed());

        context.close();

        assertTrue(service.isDestroyed());
    }
}
