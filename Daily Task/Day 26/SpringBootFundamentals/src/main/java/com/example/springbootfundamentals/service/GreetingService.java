package com.example.springbootfundamentals.service;

import com.example.springbootfundamentals.config.AppProperties;
import com.example.springbootfundamentals.model.Greeting;
import com.example.springbootfundamentals.repository.GreetingRepository;
import org.springframework.stereotype.Service;

@Service
public class GreetingService {

    private final AppProperties appProperties;
    private final GreetingRepository greetingRepository;

    public GreetingService(AppProperties appProperties, GreetingRepository greetingRepository) {
        this.appProperties = appProperties;
        this.greetingRepository = greetingRepository;
    }

    public Greeting greet(String recipient) {
        String resolvedRecipient = recipient == null || recipient.isBlank()
                ? greetingRepository.defaultRecipient()
                : recipient;
        String message = appProperties.getGreeting() + ", " + resolvedRecipient + "!";
        return new Greeting(appProperties.getName(), message, resolvedRecipient);
    }
}
