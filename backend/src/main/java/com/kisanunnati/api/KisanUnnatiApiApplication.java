package com.kisanunnati.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot Application entry point for Kisan Unnati API.
 * Serves as the backend for the agricultural marketplace platform.
 */
@SpringBootApplication
public class KisanUnnatiApiApplication {

    public static void main(String[] args) {
        // Must be set as a system property before SpringApplication.run to prevent RestartLauncher port collisions
        System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(KisanUnnatiApiApplication.class, args);
    }
}
