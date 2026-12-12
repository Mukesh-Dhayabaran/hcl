package com.example.notificationlab;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

@Configuration
@ComponentScan(basePackageClasses = NotificationLabConfiguration.class)
public class NotificationLabConfiguration {
    @Bean
    @Scope("prototype")
    public NotificationRequest notificationRequest() {
        return new NotificationRequest();
    }
}
