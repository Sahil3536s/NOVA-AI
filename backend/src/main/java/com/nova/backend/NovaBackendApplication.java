package com.nova.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * NOVA AI Personal Operating System — Spring Boot Backend
 * Stage 7: Automation & Task Scheduling System
 */
@SpringBootApplication
@EnableScheduling
public class NovaBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(NovaBackendApplication.class, args);
    }
}

