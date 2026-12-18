package com.iams.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.iams")
public class IamsSpringApplication {

    public static void main(String[] args) {
        SpringApplication.run(IamsSpringApplication.class, args);
    }
}
