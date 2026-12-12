package com.example.springbootfundamentals;

import com.example.springbootfundamentals.service.DemoFeature;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class DevProfileTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Environment environment;

    @Test
    void devProfileCreatesConditionalFeatureAndUsesDevPort() {
        assertThat(applicationContext.getBean(DemoFeature.class).description())
                .isEqualTo("Conditional feature is enabled");
        assertThat(environment.getProperty("server.port")).isEqualTo("8081");
    }
}
