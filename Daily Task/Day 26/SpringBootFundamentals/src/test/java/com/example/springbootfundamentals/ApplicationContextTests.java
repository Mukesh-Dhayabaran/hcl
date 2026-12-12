package com.example.springbootfundamentals;

import com.example.springbootfundamentals.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class ApplicationContextTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AppProperties appProperties;

    @Test
    void applicationContextStartsAndBindsDevConfiguration() {
        assertThat(applicationContext.containsBean("greetingController")).isTrue();
        assertThat(appProperties.getName()).isEqualTo("Spring Boot Fundamentals (Development)");
        assertThat(appProperties.getGreeting()).isEqualTo("Hello from development");
        assertThat(appProperties.getFeature().isEnabled()).isTrue();
    }
}
