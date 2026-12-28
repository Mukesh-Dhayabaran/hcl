package com.hcl.assignment9;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Assignment9Application {

    private static final Logger logger = LoggerFactory.getLogger(Assignment9Application.class);

    public static void main(String[] args) {
        SpringApplication.run(Assignment9Application.class, args);
    }

    @Bean
    ApplicationRunner logApplicationReady() {
        return args -> logger.info("Assignment 9 logging and monitoring application started");
    }
}
