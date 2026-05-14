package com.parkease.eureka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * ParkEase Eureka Service Discovery Server
 *
 * All microservices register here on startup.
 * This must be started FIRST before any other service.
 *
 * Dashboard: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer        // ← This single annotation turns it into a registry
public class EurekaServerApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(EurekaServerApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
        logger.info("==============================================");
        logger.info("  ParkEase Eureka Server started successfully ");
        logger.info("  Dashboard: http://localhost:8761            ");
        logger.info("==============================================");
    }
}