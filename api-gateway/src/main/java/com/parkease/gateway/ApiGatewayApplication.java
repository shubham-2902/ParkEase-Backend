package com.parkease.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * ParkEase API Gateway
 *
 * Single entry point for all microservices.
 * Handles JWT validation and request routing.
 *
 * Start Order: 1) Eureka Server → 2) API Gateway → 3) All other services
 */
@SpringBootApplication
@EnableDiscoveryClient          // Registers with Eureka
public class ApiGatewayApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(ApiGatewayApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
        logger.info("================================================");
        logger.info("  ParkEase API Gateway started on port 8080     ");
        logger.info("  All requests flow through this gateway        ");
        logger.info("================================================");
    }
}