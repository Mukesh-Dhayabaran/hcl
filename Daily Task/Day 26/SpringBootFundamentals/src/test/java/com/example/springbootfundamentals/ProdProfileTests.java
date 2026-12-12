package com.example.springbootfundamentals;

import com.example.springbootfundamentals.config.AppProperties;
import com.example.springbootfundamentals.service.DemoFeature;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("prod")
class ProdProfileTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Environment environment;

    @Autowired
    private AppProperties appProperties;

    @Test
    void prodProfileDoesNotCreateConditionalFeatureAndUsesProdSettings() {
        assertThatThrownBy(() -> applicationContext.getBean(DemoFeature.class))
                .isInstanceOf(NoSuchBeanDefinitionException.class);
        assertThat(environment.getProperty("server.port")).isEqualTo("8080");
        assertThat(appProperties.getName()).isEqualTo("Spring Boot Fundamentals (Production)");
        assertThat(appProperties.getGreeting()).isEqualTo("Hello from production");
        assertThat(appProperties.getFeature().isEnabled()).isFalse();
    }
}
