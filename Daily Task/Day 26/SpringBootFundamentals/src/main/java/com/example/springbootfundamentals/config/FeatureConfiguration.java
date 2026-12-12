package com.example.springbootfundamentals.config;

import com.example.springbootfundamentals.service.DemoFeature;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class FeatureConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "app.feature", name = "enabled", havingValue = "true")
    DemoFeature demoFeature() {
        return new DemoFeature("Conditional feature is enabled");
    }
}
