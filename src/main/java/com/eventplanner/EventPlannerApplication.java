package com.eventplanner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

import com.eventplanner.config.AppProperties;

/**
 * EventPlanner application entry point.
 * Bootstraps Spring Boot with auto-configuration, async support, and typed properties.
 */
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class EventPlannerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventPlannerApplication.class, args);
    }
}
